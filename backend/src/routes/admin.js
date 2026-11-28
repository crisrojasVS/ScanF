import bcrypt from 'bcryptjs';
import { Router } from 'express';
import { z } from 'zod';
import { execute, isDuplicate, query, queryOne, transaction } from '../db.js';
import { asyncHandler, badRequest, conflict, notFound } from '../errors.js';
import { adminOnly } from '../middleware/auth.js';
import { insertNotifications } from '../services/notificationService.js';
import { getProductByBarcodeFromDb } from '../services/productService.js';
import { sendPushToUsers } from '../services/push.js';
import { adminUserDto } from '../utils/mappers.js';
import {
  barcodeSchema,
  emailSchema,
  likeTerm,
  nameSchema,
  parseId,
  parsePagination,
  passwordSchema,
} from '../utils/validation.js';

export const adminRouter = Router();
adminRouter.use(...adminOnly);

// --- Estadísticas ----------------------------------------------------------------------------

adminRouter.get(
  '/stats',
  asyncHandler(async (req, res) => {
    const one = async (sql) => (await queryOne(sql)).n;
    const [totalUsers, totalScans, totalProducts, pendingReports, newMessages] = await Promise.all([
      one('SELECT COUNT(*) AS n FROM users'),
      one('SELECT COUNT(*) AS n FROM scans'),
      one('SELECT COUNT(*) AS n FROM products'),
      one("SELECT COUNT(*) AS n FROM reports WHERE status = 'pending'"),
      one("SELECT COUNT(*) AS n FROM contact_messages WHERE status = 'new'"),
    ]);
    const topProducts = await query(
      `SELECT p.id AS productId, p.name, COUNT(*) AS scans
       FROM scans s JOIN products p ON p.id = s.product_id
       GROUP BY p.id, p.name ORDER BY scans DESC, p.id LIMIT 5`,
    );
    res.json({ totalUsers, totalScans, totalProducts, pendingReports, newMessages, topProducts });
  }),
);

// --- Usuarios ------------------------------------------------------------------------------------

const createUserSchema = z.object({
  name: nameSchema,
  email: emailSchema,
  password: passwordSchema,
  role: z.enum(['user', 'admin'], { errorMap: () => ({ message: 'role debe ser user o admin' }) }),
});

const updateUserSchema = z
  .object({
    role: z.enum(['user', 'admin']).optional(),
    isActive: z.boolean().optional(),
  })
  .refine((v) => v.role !== undefined || v.isActive !== undefined, { message: 'Envía role o isActive' });

const getUser = (id) =>
  queryOne('SELECT id, name, email, role, is_active, created_at FROM users WHERE id = ?', [id]);

adminRouter.get(
  '/users',
  asyncHandler(async (req, res) => {
    const { page, limit, offset } = parsePagination(req.query, { defaultLimit: 50 });
    const conditions = [];
    const params = [];
    if (typeof req.query.q === 'string' && req.query.q.trim()) {
      const term = likeTerm(req.query.q);
      conditions.push('(name LIKE ? OR email LIKE ?)');
      params.push(term, term);
    }
    if (req.query.role === 'user' || req.query.role === 'admin') {
      conditions.push('role = ?');
      params.push(req.query.role);
    }
    if (req.query.isActive === 'true' || req.query.isActive === 'false') {
      conditions.push('is_active = ?');
      params.push(req.query.isActive === 'true' ? 1 : 0);
    }
    const where = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';
    const rows = await query(
      `SELECT id, name, email, role, is_active, created_at FROM users ${where}
       ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?`,
      [...params, limit, offset],
    );
    const [{ total }] = await query(`SELECT COUNT(*) AS total FROM users ${where}`, params);
    res.json({ data: rows.map(adminUserDto), page, limit, total });
  }),
);

adminRouter.post(
  '/users',
  asyncHandler(async (req, res) => {
    const { name, email, password, role } = createUserSchema.parse(req.body);
    const hash = await bcrypt.hash(password, 10);
    try {
      const result = await execute(
        'INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)',
        [name, email, hash, role],
      );
      res.status(201).json(adminUserDto(await getUser(result.insertId)));
    } catch (error) {
      if (isDuplicate(error)) throw conflict('EMAIL_ALREADY_EXISTS', 'El correo ya está registrado');
      throw error;
    }
  }),
);

adminRouter.get(
  '/users/:id',
  asyncHandler(async (req, res) => {
    const user = await getUser(parseId(req.params.id));
    if (!user) throw notFound('NOT_FOUND', 'Usuario no encontrado');
    res.json(adminUserDto(user));
  }),
);

adminRouter.patch(
  '/users/:id',
  asyncHandler(async (req, res) => {
    const id = parseId(req.params.id);
    const body = updateUserSchema.parse(req.body);
    // Un administrador no puede quitarse el rol ni desactivarse: se quedaría sin acceso.
    if (id === req.user.id) {
      throw badRequest('CANNOT_MODIFY_SELF', 'No puedes modificar tu propia cuenta');
    }

    const sets = [];
    const params = [];
    if (body.role !== undefined) {
      sets.push('role = ?');
      params.push(body.role);
    }
    if (body.isActive !== undefined) {
      sets.push('is_active = ?');
      params.push(body.isActive ? 1 : 0);
    }
    await execute(`UPDATE users SET ${sets.join(', ')} WHERE id = ?`, [...params, id]);

    const user = await getUser(id);
    if (!user) throw notFound('NOT_FOUND', 'Usuario no encontrado');
    res.json(adminUserDto(user));
  }),
);

adminRouter.delete(
  '/users/:id',
  asyncHandler(async (req, res) => {
    const id = parseId(req.params.id);
    if (id === req.user.id) {
      throw badRequest('CANNOT_MODIFY_SELF', 'No puedes eliminar tu propia cuenta');
    }
    const result = await execute('DELETE FROM users WHERE id = ?', [id]);
    if (result.affectedRows === 0) throw notFound('NOT_FOUND', 'Usuario no encontrado');
    res.status(204).end();
  }),
);

// --- Alertas push --------------------------------------------------------------------------------

const alertSchema = z.object({
  title: z.string({ required_error: 'El título es obligatorio' }).trim().min(1, 'El título es obligatorio').max(120),
  body: z.string({ required_error: 'El mensaje es obligatorio' }).trim().min(1, 'El mensaje es obligatorio').max(300),
  barcode: barcodeSchema.optional(),
  audience: z.enum(['all']).optional(),
});

/**
 * Alerta del administrador. Con `barcode`: solo a quienes escanearon ese producto.
 * Sin `barcode` (audience "all"): a todos los usuarios activos.
 */
adminRouter.post(
  '/notifications',
  asyncHandler(async (req, res) => {
    const { title, body, barcode } = alertSchema.parse(req.body);

    let product = null;
    let recipients;
    if (barcode) {
      product = await getProductByBarcodeFromDb(barcode);
      if (!product) throw notFound('PRODUCT_NOT_FOUND', 'Ese producto no existe en el catálogo');
      recipients = await query(
        `SELECT DISTINCT u.id FROM scans s JOIN users u ON u.id = s.user_id
         WHERE s.product_id = ? AND u.is_active = 1`,
        [product.id],
      );
    } else {
      recipients = await query("SELECT id FROM users WHERE role = 'user' AND is_active = 1");
    }
    const userIds = recipients.map((r) => r.id);

    const type = product ? 'product_alert' : 'system';
    await transaction((connection) =>
      insertNotifications(connection, userIds, { title, body, type, refId: product?.id ?? null }),
    );

    // Se responde 202 y el envío continúa en segundo plano.
    res.status(202).json({ recipients: userIds.length });
    sendPushToUsers(userIds, {
      title,
      body,
      type,
      refId: product?.id ?? '',
      barcode: product?.barcode ?? '',
    });
  }),
);
