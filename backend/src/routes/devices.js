import { Router } from 'express';
import { z } from 'zod';
import { execute, queryOne } from '../db.js';
import { asyncHandler } from '../errors.js';
import { requireAuth } from '../middleware/auth.js';

export const devicesRouter = Router();
devicesRouter.use(requireAuth);

const deviceSchema = z.object({
  fcmToken: z.string({ required_error: 'El token es obligatorio' }).trim().min(10, 'Token no válido').max(255),
  platform: z.enum(['android']).optional(),
});

/**
 * Registra el token FCM del dispositivo para el usuario con sesión.
 * Si el token ya existía (otro usuario inició sesión en el mismo teléfono) se reasigna.
 */
devicesRouter.post(
  '/',
  asyncHandler(async (req, res) => {
    const { fcmToken } = deviceSchema.parse(req.body);
    const existing = await queryOne('SELECT id FROM device_tokens WHERE fcm_token = ?', [fcmToken]);
    await execute(
      `INSERT INTO device_tokens (user_id, fcm_token, platform) VALUES (?, ?, 'android')
       ON DUPLICATE KEY UPDATE user_id = VALUES(user_id), last_used_at = CURRENT_TIMESTAMP`,
      [req.user.id, fcmToken],
    );
    res.status(existing ? 200 : 201).json({ fcmToken, platform: 'android' });
  }),
);

/** Desasocia el dispositivo (cerrar sesión). Es idempotente: si no existe, igual responde 204. */
devicesRouter.delete(
  '/:fcmToken',
  asyncHandler(async (req, res) => {
    await execute('DELETE FROM device_tokens WHERE fcm_token = ? AND user_id = ?', [
      req.params.fcmToken,
      req.user.id,
    ]);
    res.status(204).end();
  }),
);
