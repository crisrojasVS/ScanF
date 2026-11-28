import bcrypt from 'bcryptjs';
import { Router } from 'express';
import rateLimit from 'express-rate-limit';
import { z } from 'zod';
import { config } from '../config.js';
import { execute, isDuplicate, queryOne } from '../db.js';
import { asyncHandler, conflict, forbidden, unauthorized } from '../errors.js';
import { requireAuth, signToken } from '../middleware/auth.js';
import { userDto } from '../utils/mappers.js';
import { emailSchema, nameSchema, passwordSchema } from '../utils/validation.js';

export const authRouter = Router();

// Frena la fuerza bruta de contraseñas. Detrás de Nginx se cuenta por IP real (trust proxy).
const limiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 30,
  standardHeaders: true,
  legacyHeaders: false,
  skip: () => !config.rateLimitEnabled,
  message: {
    error: { code: 'RATE_LIMITED', message: 'Demasiados intentos. Espera unos minutos e inténtalo de nuevo.' },
  },
});

const registerSchema = z.object({
  name: nameSchema,
  email: emailSchema,
  password: passwordSchema,
});

const loginSchema = z.object({
  email: emailSchema,
  password: z.string({ required_error: 'La contraseña es obligatoria' }).min(1, 'La contraseña es obligatoria'),
});

// Hash falso para que el tiempo de respuesta no revele si el correo existe.
const DUMMY_HASH = bcrypt.hashSync('no-existe', 10);

authRouter.post(
  '/register',
  limiter,
  asyncHandler(async (req, res) => {
    const { name, email, password } = registerSchema.parse(req.body);
    const hash = await bcrypt.hash(password, 10);
    try {
      const result = await execute(
        "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, 'user')",
        [name, email, hash],
      );
      res.status(201).json({ id: result.insertId, name, email, role: 'user' });
    } catch (error) {
      if (isDuplicate(error)) throw conflict('EMAIL_ALREADY_EXISTS', 'El correo ya está registrado');
      throw error;
    }
  }),
);

authRouter.post(
  '/login',
  limiter,
  asyncHandler(async (req, res) => {
    const { email, password } = loginSchema.parse(req.body);
    const user = await queryOne('SELECT * FROM users WHERE email = ?', [email]);

    const valid = await bcrypt.compare(password, user?.password_hash ?? DUMMY_HASH);
    // Importante: este 401 usa INVALID_CREDENTIALS; la app lo distingue de "sesión vencida".
    if (!user || !valid) {
      throw unauthorized('INVALID_CREDENTIALS', 'Correo o contraseña incorrectos');
    }
    if (!user.is_active) throw forbidden('ACCOUNT_DISABLED', 'Tu cuenta está desactivada');

    res.json({
      token: signToken(user),
      expiresIn: config.jwt.expiresInSeconds,
      user: userDto(user),
    });
  }),
);

/** Cierra sesión: desasocia el dispositivo si la app manda su token FCM. */
authRouter.post(
  '/logout',
  requireAuth,
  asyncHandler(async (req, res) => {
    const fcmToken = typeof req.body?.fcmToken === 'string' ? req.body.fcmToken : null;
    if (fcmToken) {
      await execute('DELETE FROM device_tokens WHERE fcm_token = ? AND user_id = ?', [fcmToken, req.user.id]);
    }
    res.status(204).end();
  }),
);
