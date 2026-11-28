import { Router } from 'express';
import { z } from 'zod';
import { execute, query, queryOne } from '../db.js';
import { asyncHandler, notFound } from '../errors.js';
import { authorize, requireAuth } from '../middleware/auth.js';
import { requireProductByBarcode } from '../services/productService.js';
import { iso, productDto, scanItemDto } from '../utils/mappers.js';
import { barcodeSchema, likeTerm, parseId, parsePagination } from '../utils/validation.js';

export const scansRouter = Router();
scansRouter.use(requireAuth, authorize('user'));

const SELECT_SCAN = `
  SELECT s.id, s.scanned_at, (f.id IS NOT NULL) AS is_favorite,
         p.id AS product_id, p.barcode, p.name, p.brand, p.quantity, p.image_url, p.nutriscore
  FROM scans s
  JOIN products p ON p.id = s.product_id
  LEFT JOIN favorites f ON f.user_id = s.user_id AND f.product_id = s.product_id`;

/** Registra un escaneo en el historial y devuelve el producto completo (ficha). */
scansRouter.post(
  '/',
  asyncHandler(async (req, res) => {
    const { barcode } = z.object({ barcode: barcodeSchema }).parse(req.body);
    const product = await requireProductByBarcode(barcode);

    const result = await execute('INSERT INTO scans (user_id, product_id) VALUES (?, ?)', [
      req.user.id,
      product.id,
    ]);
    const scan = await queryOne(
      `SELECT s.scanned_at, EXISTS(SELECT 1 FROM favorites WHERE user_id = ? AND product_id = ?) AS is_favorite
       FROM scans s WHERE s.id = ?`,
      [req.user.id, product.id, result.insertId],
    );

    res.status(201).json({
      id: result.insertId,
      scannedAt: iso(scan.scanned_at),
      isFavorite: Boolean(scan.is_favorite),
      product: productDto(product),
    });
  }),
);

/** Historial paginado (más reciente primero). Filtros: q, onlyFavorites. */
scansRouter.get(
  '/',
  asyncHandler(async (req, res) => {
    const { page, limit, offset } = parsePagination(req.query, { defaultLimit: 20, maxLimit: 100 });

    const conditions = ['s.user_id = ?'];
    const params = [req.user.id];
    if (typeof req.query.q === 'string' && req.query.q.trim()) {
      const term = likeTerm(req.query.q);
      conditions.push('(p.name LIKE ? OR p.brand LIKE ?)');
      params.push(term, term);
    }
    if (req.query.onlyFavorites === 'true') conditions.push('f.id IS NOT NULL');
    const where = `WHERE ${conditions.join(' AND ')}`;

    const rows = await query(
      `${SELECT_SCAN} ${where} ORDER BY s.scanned_at DESC, s.id DESC LIMIT ? OFFSET ?`,
      [...params, limit, offset],
    );
    const [{ total }] = await query(
      `SELECT COUNT(*) AS total FROM scans s
       JOIN products p ON p.id = s.product_id
       LEFT JOIN favorites f ON f.user_id = s.user_id AND f.product_id = s.product_id ${where}`,
      params,
    );
    res.json({ data: rows.map(scanItemDto), page, limit, total });
  }),
);

/** Contadores de la pantalla Inicio. Va antes de "/:id". */
scansRouter.get(
  '/summary',
  asyncHandler(async (req, res) => {
    const total = await queryOne('SELECT COUNT(*) AS n FROM scans WHERE user_id = ?', [req.user.id]);
    const favorites = await queryOne('SELECT COUNT(*) AS n FROM favorites WHERE user_id = ?', [req.user.id]);
    res.json({ totalScans: total.n, totalFavorites: favorites.n });
  }),
);

scansRouter.get(
  '/:id',
  asyncHandler(async (req, res) => {
    const row = await queryOne(`${SELECT_SCAN} WHERE s.id = ? AND s.user_id = ?`, [
      parseId(req.params.id),
      req.user.id,
    ]);
    if (!row) throw notFound('NOT_FOUND', 'Escaneo no encontrado');
    res.json(scanItemDto(row));
  }),
);

scansRouter.delete(
  '/',
  asyncHandler(async (req, res) => {
    await execute('DELETE FROM scans WHERE user_id = ?', [req.user.id]);
    res.status(204).end();
  }),
);

scansRouter.delete(
  '/:id',
  asyncHandler(async (req, res) => {
    const result = await execute('DELETE FROM scans WHERE id = ? AND user_id = ?', [
      parseId(req.params.id),
      req.user.id,
    ]);
    if (result.affectedRows === 0) throw notFound('NOT_FOUND', 'Escaneo no encontrado');
    res.status(204).end();
  }),
);
