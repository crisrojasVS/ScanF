import { config } from '../config.js';

const OFF_URL = 'https://world.openfoodfacts.org/api/v2/product';

/** Número finito dentro del rango de DECIMAL(7,2) o null. */
function toNumber(value) {
  if (value === undefined || value === null || value === '') return null;
  const n = Number(value);
  if (!Number.isFinite(n) || n < 0 || n > 99999) return null;
  return Math.round(n * 100) / 100;
}

const cut = (text, max) => {
  const value = typeof text === 'string' ? text.trim() : '';
  return value ? value.slice(0, max) : null;
};

/**
 * Convierte la respuesta de Open Food Facts al formato de la tabla `products`.
 * Función pura (se prueba sin red). Devuelve null si el producto no existe.
 */
export function mapOffProduct(barcode, json) {
  if (!json || json.status !== 1 || !json.product) return null;
  const p = json.product;
  const n = p.nutriments ?? {};

  const grade = String(p.nutriscore_grade ?? p.nutrition_grades ?? '').toUpperCase();
  const nova = Number.parseInt(p.nova_group, 10);

  const kcal =
    toNumber(n['energy-kcal_100g']) ??
    (toNumber(n.energy_100g) !== null ? toNumber(n.energy_100g / 4.184) : null);

  return {
    barcode,
    name: cut(p.product_name_es, 200) ?? cut(p.product_name, 200) ?? cut(p.generic_name, 200) ?? 'Producto sin nombre',
    brand: cut(String(p.brands ?? '').split(',')[0], 150),
    quantity: cut(p.quantity, 60),
    imageUrl: cut(p.image_front_small_url ?? p.image_front_url ?? p.image_url, 500),
    nutriscore: ['A', 'B', 'C', 'D', 'E'].includes(grade) ? grade : null,
    novaGroup: nova >= 1 && nova <= 4 ? nova : null,
    calories: kcal,
    fat: toNumber(n.fat_100g),
    sugars: toNumber(n.sugars_100g),
    salt: toNumber(n.salt_100g),
    proteins: toNumber(n.proteins_100g),
    ingredients: cut(p.ingredients_text_es ?? p.ingredients_text, 5000),
  };
}

/**
 * Consulta Open Food Facts. Devuelve el producto normalizado, null si no existe,
 * o lanza un Error si el servicio no responde.
 */
export async function fetchFromOpenFoodFacts(barcode) {
  const fields = [
    'product_name', 'product_name_es', 'generic_name', 'brands', 'quantity',
    'image_front_small_url', 'image_front_url', 'image_url', 'nutriscore_grade',
    'nutrition_grades', 'nova_group', 'nutriments', 'ingredients_text',
    'ingredients_text_es',
  ].join(',');

  const response = await fetch(`${OFF_URL}/${encodeURIComponent(barcode)}.json?fields=${fields}`, {
    headers: { 'User-Agent': config.offUserAgent, Accept: 'application/json' },
    signal: AbortSignal.timeout(8000),
  });

  if (response.status === 404) return null;
  if (!response.ok) throw new Error(`Open Food Facts respondió ${response.status}`);
  return mapOffProduct(barcode, await response.json());
}
