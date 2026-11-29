import { Router } from 'express';
import { z } from 'zod';
import { execute, isDuplicate, query } from '../db.js';
import { asyncHandler, conflict, notFound } from '../errors.js';
import { authorize, requireAuth } from '../middleware/auth.js';
import { notifyFavoriteHolders } from '../services/notificationService.js';
import { getProductById, requireProductByBarcode } from '../services/productService.js';
import { productDto } from '../utils/mappers.js';
import { barcodeSchema, likeTerm, nutrientSchema, parseId, parsePagination } from '../utils/validation.js';

export const productsRouter = Router();
productsRouter.use(requireAuth);

const optionalText = (max) =>
  z
    .string()
    .trim()
    .max(max, `Máximo ${max} caracteres`)
    .nullish()
    .transform((v) => (v ? v : null));

const productSchema = z.object({
  barcode: barcodeSchema,
  name: z.string({ required_error: 'El nombre es obligatorio' }).trim().min(1, 'El nombre es obligatorio').max(200),
  brand: optionalText(150),
  quantity: optionalText(60),
  imageUrl: optionalText(500),
  nutriscore: z.enum(['A', 'B', 'C', 'D', 'E']).nullish(),
  novaGroup: z.number().int().min(1).max(4).nullish(),
  nutrition: z
    .object({
      calories100g: nutrientSchema,
      fat100g: nutrientSchema,
      sugars100g: nutrientSchema,
      salt100g: nutrientSchema,
      proteins100g: nutrientSchema,
    })
    .partial()
    .nullish(),
  ingredients: optionalText(5000),
});

/** Campos cuyo cambio justifica avisar a los usuarios que tienen el producto en favoritos. */
const NUTRITION_FIELDS = [
  'nutriscore', 'nova_group', 'calories_100g', 'fat_100g', 'sugars_100g', 'salt_100g', 'proteins_100g',
];

const columns = (p, userId) => [
  p.barcode, p.name, p.brand, p.quantity, p.imageUrl, p.nutriscore ?? null, p.novaGroup ?? null,
  p.nutrition?.calories100g ?? null, p.nutrition?.fat100g ?? null, p.nutrition?.sugars100g ?? null,
  p.nutrition?.salt100g ?? null, p.nutrition?.proteins100g ?? null, p.ingredients, userId,
];

// --- Usuario y admin: consulta ----------------------------------------------------------

/** Consulta por código sin registrar historial. Si no está en la BD, se busca en Open Food Facts. */
productsRouter.get(
  '/barcode/:barcode',
  asyncHandler(async (req, res) => {
    const barcode = barcodeSchema.parse(req.params.barcode);
    res.json(productDto(await requireProductByBarcode(barcode)));
  }),
);

productsRouter.get(
  '/:id',
  asyncHandler(async (req, res) => {
    const product = await getProductById(parseId(req.params.id));
    if (!product) throw notFound('PRODUCT_NOT_FOUND', 'Producto no encontrado');
    res.json(productDto(product));
  }),
);

// --- Solo administrador: CRUD -------------------------------------------------------------

productsRouter.get(
  '/',
  authorize('admin'),
  asyncHandler(async (req, res) => {
    const { page, limit, offset } = parsePagination(req.query, { defaultLimit: 50 });
    const params = [];
    let where = '';
    if (typeof req.query.q === 'string' && req.query.q.trim()) {
      where = 'WHERE name LIKE ? OR brand LIKE ? OR barcode LIKE ?';
      const term = likeTerm(req.query.q);
      params.push(term, term, term);
    }
    if (req.query.source === 'manual' || req.query.source === 'openfoodfacts') {
      where += `${where ? ' AND' : 'WHERE'} source = ?`;
      params.push(req.query.source);
    }
    const rows = await query(
      `SELECT * FROM products ${where} ORDER BY name LIMIT ? OFFSET ?`,
      [...params, limit, offset],
    );
    const [{ total }] = await query(`SELECT COUNT(*) AS total FROM products ${where}`, params);
    res.json({ data: rows.map(productDto), page, limit, total });
  }),
);

productsRouter.post(
  '/',
  authorize('admin'),
  asyncHandler(async (req, res) => {
    const product = productSchema.parse(req.body);
    try {
      const result = await execute(
        `INSERT INTO products
          (barcode, name, brand, quantity, image_url, nutriscore, nova_group, calories_100g,
           fat_100g, sugars_100g, salt_100g, proteins_100g, ingredients, source, updated_by)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'manual', ?)`,
        columns(product, req.user.id),
      );
      res.status(201).json(productDto(await getProductById(result.insertId)));
    } catch (error) {
      if (isDuplicate(error)) throw conflict('BARCODE_EXISTS', 'Ya existe un producto con ese código de barras');
      throw error;
    }
  }),
);

productsRouter.put(
  '/:id',
  authorize('admin'),
  asyncHandler(async (req, res) => {
    const id = parseId(req.params.id);
    const product = productSchema.parse(req.body);

    const before = await getProductById(id);
    if (!before) throw notFound('PRODUCT_NOT_FOUND', 'Producto no encontrado');

    try {
      await execute(
        `UPDATE products SET barcode = ?, name = ?, brand = ?, quantity = ?, image_url = ?,
           nutriscore = ?, nova_group = ?, calories_100g = ?, fat_100g = ?, sugars_100g = ?,
           salt_100g = ?, proteins_100g = ?, ingredients = ?, source = 'manual', updated_by = ?
         WHERE id = ?`,
        [...columns(product, req.user.id), id],
      );
    } catch (error) {
      if (isDuplicate(error)) throw conflict('BARCODE_EXISTS', 'Ya existe un producto con ese código de barras');
      throw error;
    }

    const after = await getProductById(id);
    res.json(productDto(after));

    // Si cambió la información nutricional, se avisa a quienes lo tienen en favoritos.
    const nutritionChanged = NUTRITION_FIELDS.some((field) => before[field] !== after[field]);
    if (nutritionChanged) {
      notifyFavoriteHolders(id, { name: after.name, barcode: after.barcode });
    }
  }),
);

productsRouter.delete(
  '/:id',
  authorize('admin'),
  asyncHandler(async (req, res) => {
    const result = await execute('DELETE FROM products WHERE id = ?', [parseId(req.params.id)]);
    if (result.affectedRows === 0) throw notFound('PRODUCT_NOT_FOUND', 'Producto no encontrado');
    res.status(204).end();
  }),
);
