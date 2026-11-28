/**
 * Especificación OpenAPI 3 de la API de ScanF (se sirve en /api/docs y /api/openapi.json).
 * Se genera a partir de esta tabla para mantener el catálogo en un solo lugar.
 *
 * acceso: 'public' | 'user' | 'admin' | 'any'  (any = user o admin)
 */

const endpoints = [
  // Autenticación
  ['post', '/auth/register', 'Autenticación', 'Crea una cuenta (rol user)', 'public', { name: 'Ana López', email: 'ana@correo.com', password: 'secreto1' }, '201, 400, 409'],
  ['post', '/auth/login', 'Autenticación', 'Inicia sesión y devuelve el JWT', 'public', { email: 'user@scanf.com', password: 'User123!' }, '200, 400, 401, 403'],
  ['post', '/auth/logout', 'Autenticación', 'Cierra sesión (opcional: fcmToken para desasociar el dispositivo)', 'any', { fcmToken: 'token-fcm' }, '204, 401'],

  // Perfil
  ['get', '/users/me', 'Perfil', 'Perfil del usuario autenticado', 'any', null, '200, 401'],
  ['put', '/users/me', 'Perfil', 'Edita nombre y correo', 'any', { name: 'Ana López', email: 'ana@correo.com' }, '200, 400, 401, 409'],
  ['put', '/users/me/password', 'Perfil', 'Cambia la contraseña', 'any', { currentPassword: 'secreto1', newPassword: 'nuevo123' }, '204, 400, 401'],
  ['delete', '/users/me', 'Perfil', 'Elimina la cuenta propia (solo rol user)', 'any', null, '204, 401, 403'],

  // Dispositivos
  ['post', '/devices', 'Dispositivos', 'Registra el token FCM del dispositivo', 'any', { fcmToken: 'token-fcm-de-ejemplo', platform: 'android' }, '200, 201, 400, 401'],
  ['delete', '/devices/{fcmToken}', 'Dispositivos', 'Desasocia el dispositivo (idempotente)', 'any', null, '204, 401'],

  // Productos
  ['get', '/products/barcode/{barcode}', 'Productos', 'Consulta por código de barras (Open Food Facts si no está en la BD)', 'any', null, '200, 401, 404, 502'],
  ['get', '/products/{id}', 'Productos', 'Detalle de un producto', 'any', null, '200, 401, 404'],
  ['get', '/products', 'Productos', 'Lista paginada con búsqueda (q, source, page, limit)', 'admin', null, '200, 401, 403'],
  ['post', '/products', 'Productos', 'Crea un producto manual', 'admin', { barcode: '7613034626844', name: 'Barra de chocolate', brand: 'Nestlé', quantity: '100 g', nutriscore: 'D', novaGroup: 4, nutrition: { calories100g: 535, fat100g: 30, sugars100g: 56, salt100g: 0.2, proteins100g: 7 }, ingredients: 'Azúcar, leche...' }, '201, 400, 401, 403, 409'],
  ['put', '/products/{id}', 'Productos', 'Reemplaza los datos del producto', 'admin', { barcode: '7613034626844', name: 'Barra de chocolate', nutrition: { sugars100g: 52 } }, '200, 400, 401, 403, 404, 409'],
  ['delete', '/products/{id}', 'Productos', 'Elimina un producto', 'admin', null, '204, 401, 403, 404'],

  // Escaneos
  ['post', '/scans', 'Escaneos', 'Registra un escaneo y devuelve el producto', 'user', { barcode: '7613034626844' }, '201, 400, 401, 403, 404, 502'],
  ['get', '/scans', 'Escaneos', 'Historial paginado (q, onlyFavorites, page, limit máx. 100)', 'user', null, '200, 401, 403'],
  ['get', '/scans/summary', 'Escaneos', 'Contadores: totalScans y totalFavorites', 'user', null, '200, 401, 403'],
  ['get', '/scans/{id}', 'Escaneos', 'Detalle de un escaneo propio', 'user', null, '200, 401, 403, 404'],
  ['delete', '/scans/{id}', 'Escaneos', 'Borra un escaneo propio', 'user', null, '204, 401, 403, 404'],
  ['delete', '/scans', 'Escaneos', 'Vacía el historial propio', 'user', null, '204, 401, 403'],

  // Favoritos
  ['get', '/favorites', 'Favoritos', 'Lista de favoritos', 'user', null, '200, 401, 403'],
  ['post', '/favorites', 'Favoritos', 'Marca un producto como favorito', 'user', { productId: 2 }, '201, 400, 401, 403, 404, 409'],
  ['delete', '/favorites/{productId}', 'Favoritos', 'Quita un favorito', 'user', null, '204, 401, 403, 404'],

  // Listas de compras
  ['get', '/lists', 'Listas de compras', 'Listas propias con itemCount y checkedCount', 'user', null, '200, 401, 403'],
  ['post', '/lists', 'Listas de compras', 'Crea una lista', 'user', { name: 'Compra de la semana' }, '201, 400, 401, 403'],
  ['get', '/lists/{id}', 'Listas de compras', 'Detalle con sus artículos', 'user', null, '200, 401, 403, 404'],
  ['put', '/lists/{id}', 'Listas de compras', 'Renombra la lista', 'user', { name: 'Fiesta' }, '200, 400, 401, 403, 404'],
  ['delete', '/lists/{id}', 'Listas de compras', 'Elimina la lista', 'user', null, '204, 401, 403, 404'],
  ['post', '/lists/{id}/items', 'Listas de compras', 'Agrega un artículo por barcode o por name (si ya existe suma cantidad)', 'user', { barcode: '7613034626844', quantity: 2 }, '200, 201, 400, 401, 403, 404'],
  ['patch', '/lists/{id}/items/{itemId}', 'Listas de compras', 'Marca como comprado y/o cambia la cantidad', 'user', { isChecked: true, quantity: 3 }, '200, 400, 401, 403, 404'],
  ['delete', '/lists/{id}/items/{itemId}', 'Listas de compras', 'Quita un artículo', 'user', null, '204, 401, 403, 404'],
  ['delete', '/lists/{id}/items?checked=true', 'Listas de compras', 'Quita todos los artículos comprados', 'user', null, '204, 401, 403, 404'],

  // Reportes
  ['post', '/reports', 'Reportes', 'El usuario reporta un dato incorrecto', 'user', { productId: 2, type: 'wrong_nutrition', description: 'Los azúcares no coinciden con la etiqueta.' }, '201, 400, 401, 403, 404'],
  ['get', '/reports/mine', 'Reportes', 'Reportes propios con estado y respuesta', 'user', null, '200, 401, 403'],
  ['get', '/reports', 'Reportes', 'Bandeja del administrador (status, page, limit)', 'admin', null, '200, 401, 403'],
  ['get', '/reports/{id}', 'Reportes', 'Detalle de un reporte', 'admin', null, '200, 401, 403, 404'],
  ['patch', '/reports/{id}/resolve', 'Reportes', 'Resuelve o rechaza; corrige el producto y envía push al usuario', 'admin', { status: 'resolved', adminResponse: 'Corregimos el valor.', productChanges: { sugars100g: 52 } }, '200, 400, 401, 403, 404, 409'],
  ['delete', '/reports/{id}', 'Reportes', 'Elimina un reporte', 'admin', null, '204, 401, 403, 404'],

  // Notificaciones
  ['get', '/notifications', 'Notificaciones', 'Bandeja propia', 'any', null, '200, 401'],
  ['patch', '/notifications/{id}/read', 'Notificaciones', 'Marca como leída', 'any', null, '200, 401, 404'],
  ['delete', '/notifications/{id}', 'Notificaciones', 'Elimina una notificación propia', 'any', null, '204, 401, 404'],
  ['post', '/admin/notifications', 'Notificaciones', 'Alerta push (con barcode: a quienes escanearon ese producto; sin barcode: a todos)', 'admin', { title: 'Retiro de producto', body: 'Revisa tu despensa.', barcode: '7613034626844' }, '202, 400, 401, 403, 404'],

  // Contáctame
  ['post', '/contact', 'Contáctame', 'Envía el formulario (público; token opcional)', 'public', { name: 'Ana López', email: 'ana@correo.com', subject: 'Sugerencia', message: 'Me gustaría ver alérgenos.' }, '201, 400, 429'],
  ['get', '/contact', 'Contáctame', 'Lista mensajes (status: new | read | answered)', 'admin', null, '200, 400, 401, 403'],
  ['patch', '/contact/{id}', 'Contáctame', 'Cambia estado y/o guarda la respuesta', 'admin', { status: 'answered', adminResponse: 'Gracias, lo tomaremos en cuenta.' }, '200, 400, 401, 403, 404'],
  ['delete', '/contact/{id}', 'Contáctame', 'Elimina un mensaje', 'admin', null, '204, 401, 403, 404'],

  // Administración
  ['get', '/admin/users', 'Administración', 'Lista usuarios (q, role, isActive, page, limit)', 'admin', null, '200, 401, 403'],
  ['post', '/admin/users', 'Administración', 'Crea un usuario con rol', 'admin', { name: 'Luis', email: 'luis@correo.com', password: 'secreto1', role: 'admin' }, '201, 400, 401, 403, 409'],
  ['get', '/admin/users/{id}', 'Administración', 'Detalle de un usuario', 'admin', null, '200, 401, 403, 404'],
  ['patch', '/admin/users/{id}', 'Administración', 'Cambia rol y/o activa o desactiva la cuenta', 'admin', { role: 'admin', isActive: false }, '200, 400, 401, 403, 404'],
  ['delete', '/admin/users/{id}', 'Administración', 'Elimina un usuario', 'admin', null, '204, 400, 401, 403, 404'],
  ['get', '/admin/stats', 'Administración', 'Totales y top 5 de productos escaneados', 'admin', null, '200, 401, 403'],

  // Sistema
  ['get', '/health', 'Sistema', 'Estado de la API y de la base de datos', 'public', null, '200, 503'],
];

const ACCESS_LABEL = {
  public: 'Público',
  user: 'Solo rol user',
  admin: 'Solo rol admin',
  any: 'Cualquier sesión (user o admin)',
};

const DESCRIPTIONS = {
  200: 'OK', 201: 'Creado', 202: 'Aceptado', 204: 'Sin contenido',
  400: 'Datos no válidos (VALIDATION_ERROR u otro código de negocio)',
  401: 'Sin token, token inválido o vencido',
  403: 'El rol no tiene permiso',
  404: 'No existe', 409: 'Conflicto', 429: 'Demasiadas peticiones',
  502: 'Falló el servicio externo (Open Food Facts)', 503: 'Servicio no disponible',
};

const paths = {};
for (const [method, fullPath, tag, summary, access, body, codes] of endpoints) {
  const [path] = fullPath.split('?');
  const operation = {
    tags: [tag],
    summary,
    description: `Acceso: ${ACCESS_LABEL[access]}`,
    responses: Object.fromEntries(
      codes.split(',').map((c) => c.trim().split(' ')[0]).map((code) => [
        code,
        {
          description: DESCRIPTIONS[code] ?? code,
          ...(Number(code) >= 400
            ? { content: { 'application/json': { schema: { $ref: '#/components/schemas/Error' } } } }
            : {}),
        },
      ]),
    ),
  };
  if (access !== 'public') operation.security = [{ bearerAuth: [] }];
  if (body) {
    operation.requestBody = {
      required: true,
      content: { 'application/json': { schema: { type: 'object' }, example: body } },
    };
  }
  const params = [...path.matchAll(/\{(\w+)\}/g)].map(([, name]) => ({
    name, in: 'path', required: true, schema: { type: name === 'barcode' || name === 'fcmToken' ? 'string' : 'integer' },
  }));
  if (fullPath.includes('?checked=true')) {
    params.push({ name: 'checked', in: 'query', required: true, schema: { type: 'boolean' } });
  }
  if (params.length) operation.parameters = params;

  paths[path] ??= {};
  paths[path][method] = operation;
}

export const openApiSpec = {
  openapi: '3.0.3',
  info: {
    title: 'ScanF API',
    version: '1.0.0',
    description:
      'API REST de ScanF: escáner de productos con Open Food Facts.\n\n' +
      '**Autenticación:** `POST /auth/login` devuelve un JWT; envíalo en `Authorization: Bearer <token>`.\n\n' +
      '**Errores:** siempre `{ "error": { "code", "message", "details?" } }`.\n\n' +
      '**Roles:** `user` y `admin`; la autorización se valida en el servidor en cada endpoint (401 / 403).',
  },
  servers: [{ url: '/api/v1' }],
  tags: [...new Set(endpoints.map((e) => e[2]))].map((name) => ({ name })),
  paths,
  components: {
    securitySchemes: { bearerAuth: { type: 'http', scheme: 'bearer', bearerFormat: 'JWT' } },
    schemas: {
      Error: {
        type: 'object',
        properties: {
          error: {
            type: 'object',
            properties: {
              code: { type: 'string', example: 'VALIDATION_ERROR' },
              message: { type: 'string', example: 'El correo no es válido' },
              details: {
                type: 'array',
                items: { type: 'object', properties: { field: { type: 'string' }, message: { type: 'string' } } },
              },
            },
          },
        },
      },
    },
  },
};
