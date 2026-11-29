import { Router } from 'express';
import { z } from 'zod';
import { execute, query, queryOne, transaction } from '../db.js';
import { asyncHandler, conflict, notFound } from '../errors.js';
import { authorize, requireAuth } from '../middleware/auth.js';
import {
  clip,
  insertNotifications,
  notifyAdmins,
  notifyFavoriteHolders,
} from '../services/notificationService.js';
import { getProductById } from '../services/productService.js';
import { sendPushToUsers } from '../services/push.js';
import { adminReportDto, iso, myReportDto } from '../utils/mappers.js';
import { nutrientSchema, parseId, parsePagination } from '../utils/validation.js';

export const reportsRouter = Router();
reportsRouter.use(requireAuth);

const REPORT_TYPES = ['wrong_nutrition', 'wrong_ingredients', 'wrong_name', 'wrong_image', 'other'];
const STATUSES = ['pending', 'resolved', 'rejected'];

const SELECT_REPORT = `
  SELECT r.id, r.type, r.description, r.status, r.admin_response, r.created_at, r.resolved_at,
         r.product_id, p.barcode, p.name AS product_name,
         r.user_id, u.name AS user_name, u.email AS user_email
  FROM reports r
  JOIN products p ON p.id = r.product_id
  JOIN users u ON u.id = r.user_id`;

const createSchema = z.object({
  productId: z.number({ required_error: 'productId es obligatorio' }).int().positive(),
  type: z.enum(REPORT_TYPES, { errorMap: () => ({ message: 'Tipo de reporte no válido' }) }),
  description: z
    .string({ required_error: 'Describe el problema' })
    .trim()
    .min(10, 'Describe el problema (mínimo 10 caracteres)')
    .max(500, 'Máximo 500 caracteres'),
});

const resolveSchema = z.object({
  status: z.enum(['resolved', 'rejected'], { errorMap: () => ({ message: 'status debe ser resolved o rejected' }) }),
  adminResponse: z
    .string({ required_error: 'Escribe una respuesta para el usuario' })
    .trim()
    .min(1, 'Escribe una respuesta para el usuario')
    .max(500),
  productChanges: z
    .object({
      calories100g: nutrientSchema,
      fat100g: nutrientSchema,
      sugars100g: nutrientSchema,
      salt100g: nutrientSchema,
      proteins100g: nutrientSchema,
    })
    .partial()
    .nullish(),
});

const NUTRIENT_COLUMNS = {
  calories100g: 'calories_100g',
  fat100g: 'fat_100g',
  sugars100g: 'sugars_100g',
  salt100g: 'salt_100g',
  proteins100g: 'proteins_100g',
};

// --- Usuario ----------------------------------------------------------------------------------

reportsRouter.post(
  '/',
  authorize('user'),
  asyncHandler(async (req, res) => {
    const { productId, type, description } = createSchema.parse(req.body);
    const product = await getProductById(productId);
    if (!product) throw notFound('PRODUCT_NOT_FOUND', 'Producto no encontrado');

    const result = await execute(
      'INSERT INTO reports (user_id, product_id, type, description) VALUES (?, ?, ?, ?)',
      [req.user.id, productId, type, description],
    );
    res.status(201).json({ id: result.insertId, status: 'pending', createdAt: new Date().toISOString() });

    // Los administradores se enteran al momento de que hay un reporte por revisar.
    notifyAdmins({
      title: 'Nuevo reporte pendiente',
      body: clip(`${product.name}: ${description}`, 120),
      type: 'new_report',
      refId: result.insertId,
      barcode: product.barcode,
    });
  }),
);

/** Reportes propios con su estado y la respuesta del administrador. Va antes de "/:id". */
reportsRouter.get(
  '/mine',
  authorize('user'),
  asyncHandler(async (req, res) => {
    const rows = await query(`${SELECT_REPORT} WHERE r.user_id = ? ORDER BY r.created_at DESC, r.id DESC`, [
      req.user.id,
    ]);
    res.json({ data: rows.map(myReportDto) });
  }),
);

// --- Administrador -----------------------------------------------------------------------------

reportsRouter.get(
  '/',
  authorize('admin'),
  asyncHandler(async (req, res) => {
    const { page, limit, offset } = parsePagination(req.query);
    const params = [];
    let where = '';
    if (typeof req.query.status === 'string' && STATUSES.includes(req.query.status)) {
      where = 'WHERE r.status = ?';
      params.push(req.query.status);
    }
    const rows = await query(
      `${SELECT_REPORT} ${where} ORDER BY r.created_at DESC, r.id DESC LIMIT ? OFFSET ?`,
      [...params, limit, offset],
    );
    const [{ total }] = await query(`SELECT COUNT(*) AS total FROM reports r ${where}`, params);
    res.json({ data: rows.map(adminReportDto), page, limit, total });
  }),
);

reportsRouter.get(
  '/:id',
  authorize('admin'),
  asyncHandler(async (req, res) => {
    const row = await queryOne(`${SELECT_REPORT} WHERE r.id = ?`, [parseId(req.params.id)]);
    if (!row) throw notFound('NOT_FOUND', 'Reporte no encontrado');
    res.json(adminReportDto(row));
  }),
);

/**
 * Resuelve o rechaza un reporte. Si se resuelve, puede corregir los valores del producto.
 * En la misma transacción se guarda la notificación del usuario; después se envía el push.
 */
reportsRouter.patch(
  '/:id/resolve',
  authorize('admin'),
  asyncHandler(async (req, res) => {
    const id = parseId(req.params.id);
    const { status, adminResponse, productChanges } = resolveSchema.parse(req.body);

    const outcome = await transaction(async (connection) => {
      const [rows] = await connection.query(`${SELECT_REPORT} WHERE r.id = ? FOR UPDATE`, [id]);
      const report = rows[0];
      if (!report) throw notFound('NOT_FOUND', 'Reporte no encontrado');
      if (report.status !== 'pending') {
        throw conflict('REPORT_ALREADY_CLOSED', 'Este reporte ya fue revisado');
      }

      let productChanged = false;
      if (status === 'resolved' && productChanges) {
        const sets = [];
        const params = [];
        for (const [field, column] of Object.entries(NUTRIENT_COLUMNS)) {
          const value = productChanges[field];
          if (value !== undefined && value !== null) {
            sets.push(`${column} = ?`);
            params.push(value);
          }
        }
        if (sets.length > 0) {
          await connection.query(
            `UPDATE products SET ${sets.join(', ')}, source = 'manual', updated_by = ? WHERE id = ?`,
            [...params, req.user.id, report.product_id],
          );
          productChanged = true;
        }
      }

      await connection.query(
        `UPDATE reports SET status = ?, admin_id = ?, admin_response = ?, resolved_at = CURRENT_TIMESTAMP
         WHERE id = ?`,
        [status, req.user.id, adminResponse, id],
      );

      const title = status === 'resolved' ? 'Revisamos tu reporte' : 'Tu reporte fue revisado';
      await insertNotifications(connection, [report.user_id], {
        title,
        body: adminResponse,
        type: 'report_resolved',
        refId: id,
      });

      return {
        userId: report.user_id,
        barcode: report.barcode,
        title,
        productChanged,
        productId: report.product_id,
        productName: report.product_name,
      };
    });

    // El push va después de confirmar la transacción; si FCM falla, el reporte ya quedó resuelto.
    sendPushToUsers([outcome.userId], {
      title: outcome.title,
      body: adminResponse.slice(0, 300),
      type: 'report_resolved',
      refId: id,
      barcode: outcome.barcode,
    });

    // Si se corrigieron valores, también se avisa a quienes tienen el producto en favoritos
    // (menos a quien reportó, que ya recibió su propio aviso).
    if (outcome.productChanged) {
      notifyFavoriteHolders(outcome.productId, {
        name: outcome.productName,
        barcode: outcome.barcode,
        excludeUserIds: [outcome.userId],
      });
    }

    res.json({ id, status, resolvedAt: iso(new Date()) });
  }),
);

reportsRouter.delete(
  '/:id',
  authorize('admin'),
  asyncHandler(async (req, res) => {
    const result = await execute('DELETE FROM reports WHERE id = ?', [parseId(req.params.id)]);
    if (result.affectedRows === 0) throw notFound('NOT_FOUND', 'Reporte no encontrado');
    res.status(204).end();
  }),
);
