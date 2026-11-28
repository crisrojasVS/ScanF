import { Router } from 'express';
import { z } from 'zod';
import { execute, isDuplicate, query } from '../db.js';
import { asyncHandler, conflict, notFound } from '../errors.js';
import { authorize, requireAuth } from '../middleware/auth.js';
import { getProductById } from '../services/productService.js';
import { iso, productSummaryDto } from '../utils/mappers.js';
import { parseId, parsePagination } from '../utils/validation.js';

export const favoritesRouter = Router();
favoritesRouter.use(requireAuth, authorize('user'));

favoritesRouter.get(
  '/',
  asyncHandler(async (req, res) => {
    const { page, limit, offset } = parsePagination(req.query);
    const rows = await query(
      `SELECT f.created_at, p.id AS product_id, p.barcode, p.name, p.brand, p.quantity, p.image_url, p.nutriscore
       FROM favorites f JOIN products p ON p.id = f.product_id
       WHERE f.user_id = ? ORDER BY f.created_at DESC, f.id DESC LIMIT ? OFFSET ?`,
      [req.user.id, limit, offset],
    );
    const [{ total }] = await query('SELECT COUNT(*) AS total FROM favorites WHERE user_id = ?', [req.user.id]);
    res.json({
      data: rows.map((r) => ({ ...productSummaryDto(r), favoritedAt: iso(r.created_at) })),
      page,
      limit,
      total,
    });
  }),
);

favoritesRouter.post(
  '/',
  asyncHandler(async (req, res) => {
    const { productId } = z
      .object({ productId: z.number({ required_error: 'productId es obligatorio' }).int().positive() })
      .parse(req.body);

    if (!(await getProductById(productId))) throw notFound('PRODUCT_NOT_FOUND', 'Producto no encontrado');
    try {
      await execute('INSERT INTO favorites (user_id, product_id) VALUES (?, ?)', [req.user.id, productId]);
    } catch (error) {
      if (isDuplicate(error)) throw conflict('ALREADY_FAVORITE', 'Este producto ya está en tus favoritos');
      throw error;
    }
    res.status(201).json({ productId });
  }),
);

favoritesRouter.delete(
  '/:productId',
  asyncHandler(async (req, res) => {
    const result = await execute('DELETE FROM favorites WHERE user_id = ? AND product_id = ?', [
      req.user.id,
      parseId(req.params.productId, 'productId'),
    ]);
    if (result.affectedRows === 0) throw notFound('NOT_FOUND', 'Este producto no estaba en tus favoritos');
    res.status(204).end();
  }),
);
