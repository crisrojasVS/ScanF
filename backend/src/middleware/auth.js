import jwt from 'jsonwebtoken';
import { config } from '../config.js';
import { queryOne } from '../db.js';
import { asyncHandler, forbidden, unauthorized } from '../errors.js';

/** Genera el JWT (HS256). El rol viaja en el token, pero se revalida contra la BD en cada petición. */
export function signToken(user) {
  return jwt.sign({ role: user.role }, config.jwt.secret, {
    subject: String(user.id),
    expiresIn: config.jwt.expiresInSeconds,
  });
}

/** Valida el encabezado Authorization y devuelve el usuario vigente, o null si no viene token. */
async function authenticate(req) {
  const header = req.headers.authorization ?? '';
  const [scheme, token] = header.split(' ');
  if (scheme?.toLowerCase() !== 'bearer' || !token) return null;

  let payload;
  try {
    payload = jwt.verify(token, config.jwt.secret, { algorithms: ['HS256'] });
  } catch (error) {
    if (error.name === 'TokenExpiredError') {
      throw unauthorized('TOKEN_EXPIRED', 'Tu sesión expiró. Inicia sesión de nuevo.');
    }
    throw unauthorized('UNAUTHORIZED', 'Token no válido');
  }

  // Se consulta la BD para que desactivar una cuenta o cambiar su rol surta efecto de inmediato.
  const user = await queryOne(
    'SELECT id, name, email, role, is_active FROM users WHERE id = ?',
    [Number(payload.sub)],
  );
  if (!user) throw unauthorized('UNAUTHORIZED', 'Token no válido');
  if (!user.is_active) throw unauthorized('ACCOUNT_DISABLED', 'Tu cuenta está desactivada');

  return { id: user.id, name: user.name, email: user.email, role: user.role };
}

/** Exige sesión: 401 si falta o es inválida. */
export const requireAuth = asyncHandler(async (req, res, next) => {
  const user = await authenticate(req);
  if (!user) throw unauthorized('UNAUTHORIZED', 'Necesitas iniciar sesión');
  req.user = user;
  next();
});

/** Sesión opcional (p. ej. Contáctame): un token inválido se trata como anónimo. */
export const optionalAuth = asyncHandler(async (req, res, next) => {
  try {
    req.user = (await authenticate(req)) ?? undefined;
  } catch {
    req.user = undefined;
  }
  next();
});

/** Autorización por rol: 403 si el rol no está permitido. Va después de requireAuth. */
export const authorize =
  (...roles) =>
  (req, res, next) => {
    if (!req.user || !roles.includes(req.user.role)) {
      return next(forbidden('FORBIDDEN_ROLE', 'No tienes permiso para realizar esta acción'));
    }
    next();
  };

export const adminOnly = [requireAuth, authorize('admin')];
export const userOnly = [requireAuth, authorize('user')];
