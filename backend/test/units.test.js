// Pruebas unitarias de la lógica pura (sin base de datos ni red):  npm test
import assert from 'node:assert/strict';
import { test } from 'node:test';

// config.js exige estas variables; se fijan antes de importar los módulos.
process.env.DB_USER ??= 'test';
process.env.JWT_SECRET ??= 'secreto-de-pruebas-0123456789abcdef';

const { mapOffProduct } = await import('../src/services/openFoodFacts.js');
const { likeTerm, parsePagination, barcodeSchema } = await import('../src/utils/validation.js');
const { productDto, scanItemDto, listItemDto, iso } = await import('../src/utils/mappers.js');
const { openApiSpec } = await import('../src/docs/openapi.js');
const { buildMessage } = await import('../src/services/push.js');

const offJson = (product, status = 1) => ({ status, product });

test('Open Food Facts: mapea un producto completo', () => {
  const result = mapOffProduct(
    '7613034626844',
    offJson({
      product_name_es: 'Barra de chocolate',
      brands: 'Nestlé, Otra marca',
      quantity: '100 g',
      image_front_small_url: 'https://img/1.jpg',
      nutriscore_grade: 'd',
      nova_group: 4,
      ingredients_text_es: 'Azúcar, leche',
      nutriments: {
        'energy-kcal_100g': 535,
        fat_100g: 30,
        sugars_100g: 56.123,
        salt_100g: 0.2,
        proteins_100g: 7,
      },
    }),
  );

  assert.equal(result.name, 'Barra de chocolate');
  assert.equal(result.brand, 'Nestlé'); // solo la primera marca
  assert.equal(result.nutriscore, 'D'); // en mayúscula
  assert.equal(result.novaGroup, 4);
  assert.equal(result.calories, 535);
  assert.equal(result.sugars, 56.12); // redondeado a 2 decimales
  assert.equal(result.ingredients, 'Azúcar, leche');
});

test('Open Food Facts: producto inexistente devuelve null', () => {
  assert.equal(mapOffProduct('123', { status: 0 }), null);
  assert.equal(mapOffProduct('123', null), null);
});

test('Open Food Facts: sin nombre usa un nombre por defecto', () => {
  assert.equal(mapOffProduct('123', offJson({})).name, 'Producto sin nombre');
});

test('Open Food Facts: Nutri-Score y NOVA fuera de rango se ignoran', () => {
  const result = mapOffProduct('123', offJson({ product_name: 'X', nutriscore_grade: 'unknown', nova_group: 9 }));
  assert.equal(result.nutriscore, null);
  assert.equal(result.novaGroup, null);
});

test('Open Food Facts: calorías desde kJ cuando no vienen en kcal', () => {
  const result = mapOffProduct('123', offJson({ product_name: 'X', nutriments: { energy_100g: 418.4 } }));
  assert.equal(result.calories, 100);
});

test('Open Food Facts: valores no numéricos o fuera de rango quedan en null', () => {
  const result = mapOffProduct(
    '123',
    offJson({ product_name: 'X', nutriments: { fat_100g: 'abc', sugars_100g: -4, salt_100g: 1e9 } }),
  );
  assert.equal(result.fat, null);
  assert.equal(result.sugars, null);
  assert.equal(result.salt, null);
});

test('validación: código de barras de 8 a 14 dígitos', () => {
  assert.equal(barcodeSchema.safeParse('7613034626844').success, true);
  assert.equal(barcodeSchema.safeParse('1234567').success, false);
  assert.equal(barcodeSchema.safeParse('76130346abcde').success, false);
});

test('validación: paginación acotada', () => {
  assert.deepEqual(parsePagination({}), { page: 1, limit: 20, offset: 0 });
  assert.deepEqual(parsePagination({ page: '3', limit: '10' }), { page: 3, limit: 10, offset: 20 });
  assert.equal(parsePagination({ limit: '9999' }).limit, 100);
  assert.equal(parsePagination({ page: '-5' }).page, 1);
});

test('validación: LIKE escapa comodines del usuario', () => {
  assert.equal(likeTerm('50%_off'), '%50\\%\\_off%');
});

test('mapper: productDto tiene la forma que espera la app', () => {
  const dto = productDto({
    id: 2, barcode: '7613034626844', name: 'Barra', brand: 'Nestlé', quantity: '100 g', image_url: null,
    nutriscore: 'D', nova_group: 4, calories_100g: 535, fat_100g: 30, sugars_100g: 56, salt_100g: 0.2,
    proteins_100g: 7, ingredients: 'x',
  });
  assert.equal(dto.nutriscore, 'D');
  assert.equal(dto.novaGroup, 4);
  assert.deepEqual(dto.nutrition, {
    calories100g: 535, fat100g: 30, sugars100g: 56, salt100g: 0.2, proteins100g: 7,
  });
});

test('mapper: el historial incluye barcode y quantity (Room los guarda)', () => {
  const dto = scanItemDto({
    id: 1, scanned_at: new Date('2026-11-27T16:32:10Z'), is_favorite: 1, product_id: 2,
    barcode: '7613034626844', name: 'Barra', brand: 'Nestlé', quantity: '100 g', image_url: null, nutriscore: 'D',
  });
  assert.equal(dto.scannedAt, '2026-11-27T16:32:10.000Z');
  assert.equal(dto.isFavorite, true);
  assert.equal(dto.product.barcode, '7613034626844');
  assert.equal(dto.product.quantity, '100 g');
});

test('mapper: artículo de lista escrito a mano no tiene producto', () => {
  const dto = listItemDto({ id: 1, name: 'Plátanos', quantity: 6, is_checked: 0, product_id: null });
  assert.equal(dto.product, null);
  assert.equal(dto.isChecked, false);
});

test('mapper: iso devuelve null sin fecha', () => {
  assert.equal(iso(null), null);
});

test('OpenAPI: documenta todos los endpoints con seguridad y respuestas', () => {
  const operations = Object.values(openApiSpec.paths).flatMap((p) => Object.values(p));
  assert.ok(operations.length >= 50, `solo ${operations.length} operaciones`);
  assert.ok(openApiSpec.paths['/auth/login'].post);
  assert.equal(openApiSpec.paths['/auth/login'].post.security, undefined); // público
  assert.deepEqual(openApiSpec.paths['/admin/stats'].get.security, [{ bearerAuth: [] }]);
  assert.ok(openApiSpec.paths['/admin/stats'].get.responses['403']);
});

// --- Mensaje push (FCM) ---------------------------------------------------------------

test('push: lleva "notification" (la dibuja el sistema Android) y "data" (para abrir la pantalla)', () => {
  const message = buildMessage(['tokenA', 'tokenB'], {
    title: 'Revisamos tu reporte',
    body: 'Corregimos el valor.',
    type: 'report_resolved',
    refId: 7,
    barcode: '7613034626844',
  });

  assert.deepEqual(message.tokens, ['tokenA', 'tokenB']);
  assert.deepEqual(message.notification, { title: 'Revisamos tu reporte', body: 'Corregimos el valor.' });
  assert.equal(message.data.type, 'report_resolved');
  assert.equal(message.data.refId, '7'); // FCM exige que todo valor de data sea texto
  assert.equal(message.data.barcode, '7613034626844');
  assert.equal(message.data.title, 'Revisamos tu reporte');
  assert.equal(message.android.priority, 'high');
});

test('push: todos los valores de data son texto', () => {
  const { data } = buildMessage(['t'], { title: 't', body: 'b', type: 'system', refId: null });
  for (const [key, value] of Object.entries(data)) {
    assert.equal(typeof value, 'string', `data.${key} debe ser texto`);
  }
  assert.equal(data.refId, '');
  assert.equal(data.barcode, '');
});

test('push: los avisos de administración usan su propio canal de Android', () => {
  const channel = (type) => buildMessage(['t'], { title: 't', body: 'b', type }).android.notification.channelId;
  assert.equal(channel('new_report'), 'scanf_admin');
  assert.equal(channel('new_message'), 'scanf_admin');
  assert.equal(channel('report_resolved'), 'scanf_alerts');
  assert.equal(channel('product_alert'), 'scanf_alerts');
  assert.equal(channel('contact_replied'), 'scanf_alerts');
  assert.equal(channel('system'), 'scanf_alerts');
});

test('push: el aviso caduca a las 24 horas', () => {
  assert.equal(buildMessage(['t'], { title: 't', body: 'b', type: 'system' }).android.ttl, 86_400_000);
});
