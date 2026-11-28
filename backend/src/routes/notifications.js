import { Router } from 'express';
import { execute, query, queryOne } from '../db.js';
import { asyncHandler, notFound } from '../errors.js';
import { requireAuth } from '../middleware/auth.js';
import { notificationDto } from '../utils/mappers.js';
import { parseId, parsePagination } from '../utils/validation.js';

export const notificationsRouter = Router();
notificationsRouter.use(requireAuth);

/**
 * Bandeja del usuario. `barcode` se obtiene del producto relacionado:
 * report_resolved -> producto del reporte; product_alert -> ref_id es el id del producto.
 */
const SELECT_NOTIFICATION = `
  SELECT n.id, n.title, n.body, n.type, n.ref_id, n.is_read, n.created_at, pr.barcode
  FROM notifications n
  LEFT JOIN reports r ON n.type = 'report_resolved' AND r.id = n.ref_id
  LEFT JOIN products pr ON pr.id = CASE n.type
      WHEN 'report_resolved' THEN r.product_id
      WHEN 'product_alert' THEN n.ref_id
      ELSE NULL END`;

notificationsRouter.get(
  '/',
  asyncHandler(async (req, res) => {
    const { page, limit, offset } = parsePagination(req.query, { defaultLimit: 50 });
    const rows = await query(
      `${SELECT_NOTIFICATION} WHERE n.user_id = ? ORDER BY n.created_at DESC, n.id DESC LIMIT ? OFFSET ?`,
      [req.user.id, limit, offset],
    );
    const [{ total }] = await query('SELECT COUNT(*) AS total FROM notifications WHERE user_id = ?', [req.user.id]);
    res.json({ data: rows.map(notificationDto), page, limit, total });
  }),
);

notificationsRouter.patch(
  '/:id/read',
  asyncHandler(async (req, res) => {
    const id = parseId(req.params.id);
    await execute('UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?', [id, req.user.id]);
    const row = await queryOne(`${SELECT_NOTIFICATION} WHERE n.id = ? AND n.user_id = ?`, [id, req.user.id]);
    if (!row) throw notFound('NOT_FOUND', 'Notificación no encontrada');
    res.json(notificationDto(row));
  }),
);

notificationsRouter.delete(
  '/:id',
  asyncHandler(async (req, res) => {
    const result = await execute('DELETE FROM notifications WHERE id = ? AND user_id = ?', [
      parseId(req.params.id),
      req.user.id,
    ]);
    if (result.affectedRows === 0) throw notFound('NOT_FOUND', 'Notificación no encontrada');
    res.status(204).end();
  }),
);
