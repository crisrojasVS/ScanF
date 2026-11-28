import { execute, isDuplicate, queryOne } from '../db.js';
import { AppError, notFound } from '../errors.js';
import { fetchFromOpenFoodFacts } from './openFoodFacts.js';

export const getProductById = (id) => queryOne('SELECT * FROM products WHERE id = ?', [id]);

export const getProductByBarcodeFromDb = (barcode) =>
  queryOne('SELECT * FROM products WHERE barcode = ?', [barcode]);

/**
 * Busca el producto en la BD; si no está, lo pide a Open Food Facts y lo guarda.
 * Devuelve la fila o null si no existe en ningún lado.
 */
export async function findOrFetchProduct(barcode) {
  const existing = await getProductByBarcodeFromDb(barcode);
  if (existing) return existing;

  let data;
  try {
    data = await fetchFromOpenFoodFacts(barcode);
  } catch (error) {
    console.error('[openfoodfacts]', error.message);
    throw new AppError(
      502,
      'EXTERNAL_SERVICE_ERROR',
      'No se pudo consultar Open Food Facts. Inténtalo de nuevo en un momento.',
    );
  }
  if (!data) return null;

  try {
    const result = await execute(
      `INSERT INTO products
        (barcode, name, brand, quantity, image_url, nutriscore, nova_group,
         calories_100g, fat_100g, sugars_100g, salt_100g, proteins_100g, ingredients, source)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'openfoodfacts')`,
      [
        data.barcode, data.name, data.brand, data.quantity, data.imageUrl, data.nutriscore,
        data.novaGroup, data.calories, data.fat, data.sugars, data.salt, data.proteins,
        data.ingredients,
      ],
    );
    return getProductById(result.insertId);
  } catch (error) {
    // Dos usuarios escanearon el mismo código a la vez: ya lo guardó el otro.
    if (isDuplicate(error)) return getProductByBarcodeFromDb(barcode);
    throw error;
  }
}

/** Igual que findOrFetchProduct pero lanza 404 si no existe. */
export async function requireProductByBarcode(barcode) {
  const product = await findOrFetchProduct(barcode);
  if (!product) throw notFound('PRODUCT_NOT_FOUND', 'Producto no encontrado');
  return product;
}
