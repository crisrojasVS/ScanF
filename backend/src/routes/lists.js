import { Router } from 'express';
import { z } from 'zod';
import { execute, query, queryOne } from '../db.js';
import { asyncHandler, notFound } from '../errors.js';
import { authorize, requireAuth } from '../middleware/auth.js';
import { requireProductByBarcode } from '../services/productService.js';
import { listDto, listItemDto } from '../utils/mappers.js';
import { barcodeSchema, parseId } from '../utils/validation.js';

export const listsRouter = Router();
listsRouter.use(requireAuth, authorize('user'));

const SELECT_LIST = `
  SELECT l.id, l.name,
    (SELECT COUNT(*) FROM shopping_list_items i WHERE i.list_id = l.id) AS item_count,
    (SELECT COUNT(*) FROM shopping_list_items i WHERE i.list_id = l.id AND i.is_checked = 1) AS checked_count
  FROM shopping_lists l`;

const SELECT_ITEM = `
  SELECT i.id, i.name, i.quantity, i.is_checked,
         p.id AS product_id, p.barcode, p.brand, p.image_url, p.nutriscore
  FROM shopping_list_items i
  LEFT JOIN products p ON p.id = i.product_id`;

const nameBody = z.object({
  name: z.string({ required_error: 'El nombre es obligatorio' }).trim().min(1, 'El nombre es obligatorio').max(100),
});

const addItemBody = z
  .object({
    barcode: barcodeSchema.optional(),
    name: z.string().trim().min(1).max(200).optional(),
    quantity: z.number().int().min(1).max(99).optional(),
  })
  .refine((v) => v.barcode || v.name, { message: 'Envía un código de barras o un nombre' });

const updateItemBody = z
  .object({
    isChecked: z.boolean().optional(),
    quantity: z.number().int().min(1, 'La cantidad mínima es 1').max(99, 'La cantidad máxima es 99').optional(),
  })
  .refine((v) => v.isChecked !== undefined || v.quantity !== undefined, {
    message: 'Envía isChecked o quantity',
  });

/** Devuelve la lista solo si pertenece al usuario; si no, 404 (no revela listas ajenas). */
async function ownedList(userId, listId) {
  const list = await queryOne(`${SELECT_LIST} WHERE l.id = ? AND l.user_id = ?`, [listId, userId]);
  if (!list) throw notFound('NOT_FOUND', 'Lista no encontrada');
  return list;
}

const touch = (listId) => execute('UPDATE shopping_lists SET updated_at = CURRENT_TIMESTAMP WHERE id = ?', [listId]);

// --- Listas ----------------------------------------------------------------------------------

listsRouter.get(
  '/',
  asyncHandler(async (req, res) => {
    const rows = await query(`${SELECT_LIST} WHERE l.user_id = ? ORDER BY l.updated_at DESC, l.id DESC`, [
      req.user.id,
    ]);
    res.json({ data: rows.map(listDto) });
  }),
);

listsRouter.post(
  '/',
  asyncHandler(async (req, res) => {
    const { name } = nameBody.parse(req.body);
    const result = await execute('INSERT INTO shopping_lists (user_id, name) VALUES (?, ?)', [req.user.id, name]);
    res.status(201).json({ id: result.insertId, name, itemCount: 0, checkedCount: 0 });
  }),
);

listsRouter.get(
  '/:id',
  asyncHandler(async (req, res) => {
    const list = await ownedList(req.user.id, parseId(req.params.id));
    const items = await query(`${SELECT_ITEM} WHERE i.list_id = ? ORDER BY i.is_checked, i.id`, [list.id]);
    res.json({ ...listDto(list), items: items.map(listItemDto) });
  }),
);

listsRouter.put(
  '/:id',
  asyncHandler(async (req, res) => {
    const { name } = nameBody.parse(req.body);
    const list = await ownedList(req.user.id, parseId(req.params.id));
    await execute('UPDATE shopping_lists SET name = ? WHERE id = ?', [name, list.id]);
    res.json(listDto({ ...list, name }));
  }),
);

listsRouter.delete(
  '/:id',
  asyncHandler(async (req, res) => {
    const list = await ownedList(req.user.id, parseId(req.params.id));
    await execute('DELETE FROM shopping_lists WHERE id = ?', [list.id]);
    res.status(204).end();
  }),
);

// --- Artículos ---------------------------------------------------------------------------------

const getItem = (listId, itemId) => queryOne(`${SELECT_ITEM} WHERE i.list_id = ? AND i.id = ?`, [listId, itemId]);

/**
 * Agrega un artículo por código de barras (se busca el producto, en Open Food Facts si hace
 * falta) o por nombre libre. Si el producto ya está en la lista, se suma la cantidad (200).
 */
listsRouter.post(
  '/:id/items',
  asyncHandler(async (req, res) => {
    const list = await ownedList(req.user.id, parseId(req.params.id));
    const { barcode, name, quantity = 1 } = addItemBody.parse(req.body);

    if (barcode) {
      const product = await requireProductByBarcode(barcode);
      const existing = await queryOne(
        'SELECT id FROM shopping_list_items WHERE list_id = ? AND product_id = ?',
        [list.id, product.id],
      );
      if (existing) {
        await execute(
          'UPDATE shopping_list_items SET quantity = LEAST(99, quantity + ?), is_checked = 0 WHERE id = ?',
          [quantity, existing.id],
        );
        await touch(list.id);
        return res.status(200).json(listItemDto(await getItem(list.id, existing.id)));
      }
      const result = await execute(
        'INSERT INTO shopping_list_items (list_id, product_id, name, quantity) VALUES (?, ?, ?, ?)',
        [list.id, product.id, product.name.slice(0, 200), quantity],
      );
      await touch(list.id);
      return res.status(201).json(listItemDto(await getItem(list.id, result.insertId)));
    }

    const result = await execute(
      'INSERT INTO shopping_list_items (list_id, product_id, name, quantity) VALUES (?, NULL, ?, ?)',
      [list.id, name, quantity],
    );
    await touch(list.id);
    res.status(201).json(listItemDto(await getItem(list.id, result.insertId)));
  }),
);

/** Quita todos los artículos ya comprados: DELETE /lists/:id/items?checked=true */
listsRouter.delete(
  '/:id/items',
  asyncHandler(async (req, res) => {
    const list = await ownedList(req.user.id, parseId(req.params.id));
    if (req.query.checked === 'true') {
      await execute('DELETE FROM shopping_list_items WHERE list_id = ? AND is_checked = 1', [list.id]);
      await touch(list.id);
    }
    res.status(204).end();
  }),
);

listsRouter.patch(
  '/:id/items/:itemId',
  asyncHandler(async (req, res) => {
    const list = await ownedList(req.user.id, parseId(req.params.id));
    const itemId = parseId(req.params.itemId, 'itemId');
    const body = updateItemBody.parse(req.body);

    const sets = [];
    const params = [];
    if (body.isChecked !== undefined) {
      sets.push('is_checked = ?');
      params.push(body.isChecked ? 1 : 0);
    }
    if (body.quantity !== undefined) {
      sets.push('quantity = ?');
      params.push(body.quantity);
    }
    const result = await execute(
      `UPDATE shopping_list_items SET ${sets.join(', ')} WHERE id = ? AND list_id = ?`,
      [...params, itemId, list.id],
    );
    const item = await getItem(list.id, itemId);
    if (!item) throw notFound('NOT_FOUND', 'Artículo no encontrado');
    if (result.affectedRows > 0) await touch(list.id);
    res.json(listItemDto(item));
  }),
);

listsRouter.delete(
  '/:id/items/:itemId',
  asyncHandler(async (req, res) => {
    const list = await ownedList(req.user.id, parseId(req.params.id));
    const result = await execute('DELETE FROM shopping_list_items WHERE id = ? AND list_id = ?', [
      parseId(req.params.itemId, 'itemId'),
      list.id,
    ]);
    if (result.affectedRows === 0) throw notFound('NOT_FOUND', 'Artículo no encontrado');
    await touch(list.id);
    res.status(204).end();
  }),
);
