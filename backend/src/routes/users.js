import bcrypt from 'bcryptjs';
import { Router } from 'express';
import { z } from 'zod';
import { execute, isDuplicate, queryOne } from '../db.js';
import { asyncHandler, badRequest, conflict, forbidden } from '../errors.js';
import { requireAuth } from '../middleware/auth.js';
import { userDto } from '../utils/mappers.js';
import { emailSchema, nameSchema, passwordSchema } from '../utils/validation.js';

export const usersRouter = Router();
usersRouter.use(requireAuth);

usersRouter.get(
  '/me',
  asyncHandler(async (req, res) => {
    const user = await queryOne('SELECT id, name, email, role FROM users WHERE id = ?', [req.user.id]);
    res.json(userDto(user));
  }),
);

const profileSchema = z.object({ name: nameSchema, email: emailSchema });

usersRouter.put(
  '/me',
  asyncHandler(async (req, res) => {
    const { name, email } = profileSchema.parse(req.body);
    try {
      await execute('UPDATE users SET name = ?, email = ? WHERE id = ?', [name, email, req.user.id]);
    } catch (error) {
      if (isDuplicate(error)) throw conflict('EMAIL_ALREADY_EXISTS', 'Ese correo ya está registrado');
      throw error;
    }
    const user = await queryOne('SELECT id, name, email, role FROM users WHERE id = ?', [req.user.id]);
    res.json(userDto(user));
  }),
);

const passwordChangeSchema = z.object({
  currentPassword: z.string({ required_error: 'Ingresa tu contraseña actual' }).min(1, 'Ingresa tu contraseña actual'),
  newPassword: passwordSchema,
});

usersRouter.put(
  '/me/password',
  asyncHandler(async (req, res) => {
    const { currentPassword, newPassword } = passwordChangeSchema.parse(req.body);
    const user = await queryOne('SELECT password_hash FROM users WHERE id = ?', [req.user.id]);

    // 400 y NO 401: la app interpreta un 401 con token como "sesión vencida" y cerraría la sesión.
    if (!(await bcrypt.compare(currentPassword, user.password_hash))) {
      throw badRequest('INVALID_CURRENT_PASSWORD', 'La contraseña actual no es correcta');
    }
    const hash = await bcrypt.hash(newPassword, 10);
    await execute('UPDATE users SET password_hash = ? WHERE id = ?', [hash, req.user.id]);
    res.status(204).end();
  }),
);

usersRouter.delete(
  '/me',
  asyncHandler(async (req, res) => {
    if (req.user.role === 'admin') {
      throw forbidden('FORBIDDEN_ROLE', 'Un administrador no puede eliminar su propia cuenta');
    }
    await execute('DELETE FROM users WHERE id = ?', [req.user.id]);
    res.status(204).end();
  }),
);
