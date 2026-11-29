/**
 * Prueba de humo de punta a punta. Recorre los flujos que usa la app y verifica
 * que cada respuesta tenga la forma exacta que espera (códigos HTTP, campos y errores).
 *
 *   npm run smoke                                          (API local en :3000)
 *   BASE_URL=https://tu-dominio/api/v1 npm run smoke       (API desplegada)
 *   SMOKE_OFF=true npm run smoke                           (también consulta Open Food Facts)
 *
 * Requiere la base cargada con scanf_database.sql (usuarios admin@scanf.com y user@scanf.com).
 * Deja la base como estaba (borra lo que crea).
 */

const BASE_URL = (process.env.BASE_URL ?? 'http://localhost:3000/api/v1').replace(/\/$/, '');
const ADMIN = { email: 'admin@scanf.com', password: process.env.ADMIN_PASSWORD ?? 'Admin123!' };
const USER = { email: 'user@scanf.com', password: process.env.USER_PASSWORD ?? 'User123!' };
const SEED_BARCODE = '7613034626844'; // Barra de chocolate (viene en el SQL)

let passed = 0;
let failed = 0;

function check(name, condition, detail = '') {
  if (condition) {
    passed++;
    console.log(`  ✓ ${name}`);
  } else {
    failed++;
    console.log(`  ✗ ${name}${detail ? `  -> ${detail}` : ''}`);
  }
}

async function api(method, path, { token, body } = {}) {
  const response = await fetch(`${BASE_URL}${path}`, {
    method,
    headers: {
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const text = await response.text();
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = { raw: text };
  }
  return { status: response.status, json };
}

const section = (title) => console.log(`\n${title}`);
const errorCode = (r) => r.json?.error?.code;
const unique = Date.now().toString().slice(-9);

async function login(credentials) {
  const r = await api('POST', '/auth/login', { body: credentials });
  return { token: r.json?.token, response: r };
}

async function main() {
  console.log(`ScanF smoke test -> ${BASE_URL}`);

  // --------------------------------------------------------------------------------
  section('Sistema y autenticación');
  const health = await api('GET', '/health');
  check('GET /health = 200 y BD arriba', health.status === 200 && health.json?.db === 'up', JSON.stringify(health.json));

  const bad = await api('POST', '/auth/login', { body: { email: USER.email, password: 'incorrecta' } });
  check('login con contraseña incorrecta = 401 INVALID_CREDENTIALS', bad.status === 401 && errorCode(bad) === 'INVALID_CREDENTIALS');

  const adminLogin = await login(ADMIN);
  const adminToken = adminLogin.token;
  check('login admin = 200 con token, expiresIn y user.role admin',
    adminLogin.response.status === 200 && !!adminToken && adminLogin.response.json.expiresIn > 0 &&
      adminLogin.response.json.user?.role === 'admin');

  const userLogin = await login(USER);
  const userToken = userLogin.token;
  check('login user = 200 con role user', userLogin.response.status === 200 && userLogin.response.json.user?.role === 'user');
  if (!adminToken || !userToken) {
    console.log('\nNo se pudo iniciar sesión con los usuarios de prueba: ¿cargaste scanf_database.sql?');
    process.exit(1);
  }

  const noToken = await api('GET', '/users/me');
  check('sin token = 401 UNAUTHORIZED (no INVALID_CREDENTIALS)', noToken.status === 401 && errorCode(noToken) === 'UNAUTHORIZED');
  const garbage = await api('GET', '/users/me', { token: 'basura' });
  check('token inválido = 401', garbage.status === 401 && errorCode(garbage) !== 'INVALID_CREDENTIALS');

  const forbidden = await api('GET', '/admin/stats', { token: userToken });
  check('user en endpoint admin = 403 FORBIDDEN_ROLE', forbidden.status === 403 && errorCode(forbidden) === 'FORBIDDEN_ROLE');
  const adminOnUser = await api('GET', '/scans', { token: adminToken });
  check('admin en endpoint de usuario = 403', adminOnUser.status === 403);

  // --------------------------------------------------------------------------------
  section('Registro y perfil');
  const email = `smoke${unique}@scanf.test`;
  const shortPass = await api('POST', '/auth/register', { body: { name: 'Prueba', email, password: '123' } });
  check('registro con contraseña corta = 400 VALIDATION_ERROR con mensaje', shortPass.status === 400 &&
    errorCode(shortPass) === 'VALIDATION_ERROR' && !!shortPass.json.error.message);

  const reg = await api('POST', '/auth/register', { body: { name: 'Prueba Humo', email, password: 'secreto1' } });
  check('registro = 201 con id, name, email y role user', reg.status === 201 && reg.json?.role === 'user' && reg.json?.email === email);
  const dup = await api('POST', '/auth/register', { body: { name: 'Prueba Humo', email, password: 'secreto1' } });
  check('correo repetido = 409 EMAIL_ALREADY_EXISTS', dup.status === 409 && errorCode(dup) === 'EMAIL_ALREADY_EXISTS');

  const me = (await login({ email, password: 'secreto1' })).token;
  check('login del usuario recién registrado', !!me);

  const upd = await api('PUT', '/users/me', { token: me, body: { name: 'Prueba Editada', email } });
  check('PUT /users/me = 200 con name actualizado', upd.status === 200 && upd.json?.name === 'Prueba Editada');
  const wrongPw = await api('PUT', '/users/me/password', { token: me, body: { currentPassword: 'mala', newPassword: 'nuevo123' } });
  check('contraseña actual incorrecta = 400 (NO 401, para no cerrar la sesión en la app)',
    wrongPw.status === 400 && errorCode(wrongPw) === 'INVALID_CURRENT_PASSWORD');
  const okPw = await api('PUT', '/users/me/password', { token: me, body: { currentPassword: 'secreto1', newPassword: 'nuevo123' } });
  check('cambio de contraseña = 204', okPw.status === 204);
  check('login con la contraseña nueva', !!(await login({ email, password: 'nuevo123' })).token);

  // --------------------------------------------------------------------------------
  section('Dispositivos (push)');
  const fcm = `fcm-smoke-${unique}-abcdefghijklmnop`;
  const dev1 = await api('POST', '/devices', { token: me, body: { fcmToken: fcm, platform: 'android' } });
  check('POST /devices = 201 la primera vez', dev1.status === 201);
  const dev2 = await api('POST', '/devices', { token: me, body: { fcmToken: fcm, platform: 'android' } });
  check('POST /devices = 200 si ya existía', dev2.status === 200);
  const devDel = await api('DELETE', `/devices/${fcm}`, { token: me });
  check('DELETE /devices/{token} = 204', devDel.status === 204);

  // --------------------------------------------------------------------------------
  section('Productos y escaneo');
  const prod = await api('GET', `/products/barcode/${SEED_BARCODE}`, { token: me });
  const p = prod.json;
  check('GET /products/barcode = 200 con la forma de ProductDto',
    prod.status === 200 && p.barcode === SEED_BARCODE && p.nutriscore === 'D' && p.novaGroup === 4 &&
      typeof p.nutrition?.calories100g === 'number' && 'ingredients' in p, JSON.stringify(p));
  const badBarcode = await api('GET', '/products/barcode/abc', { token: me });
  check('código inválido = 400', badBarcode.status === 400);

  if (process.env.SMOKE_OFF === 'true') {
    const off = await api('POST', '/scans', { token: me, body: { barcode: '3017620422003' } });
    check('Open Food Facts: escanea un código que no está en la BD = 201', off.status === 201 && !!off.json?.product?.name, JSON.stringify(off.json).slice(0, 200));
  }

  const scan = await api('POST', '/scans', { token: me, body: { barcode: SEED_BARCODE } });
  check('POST /scans = 201 con id, scannedAt (ISO), isFavorite y product',
    scan.status === 201 && scan.json.id > 0 && scan.json.scannedAt?.endsWith('Z') && scan.json.isFavorite === false &&
      scan.json.product?.barcode === SEED_BARCODE, JSON.stringify(scan.json).slice(0, 200));
  const productId = scan.json.product.id;

  const history = await api('GET', '/scans?page=1&limit=100', { token: me });
  const item = history.json?.data?.[0];
  check('GET /scans = {data,page,limit,total} con barcode y quantity en product (Room los necesita)',
    history.status === 200 && history.json.total >= 1 && item?.product?.barcode === SEED_BARCODE && 'quantity' in item.product);
  const summary = await api('GET', '/scans/summary', { token: me });
  check('GET /scans/summary', summary.status === 200 && summary.json.totalScans >= 1 && 'totalFavorites' in summary.json);

  const fav = await api('POST', '/favorites', { token: me, body: { productId } });
  check('POST /favorites = 201', fav.status === 201);
  const favDup = await api('POST', '/favorites', { token: me, body: { productId } });
  check('favorito repetido = 409 ALREADY_FAVORITE', favDup.status === 409 && errorCode(favDup) === 'ALREADY_FAVORITE');
  const onlyFav = await api('GET', '/scans?onlyFavorites=true', { token: me });
  check('GET /scans?onlyFavorites=true devuelve isFavorite true', onlyFav.json?.data?.[0]?.isFavorite === true);
  const search = await api('GET', '/scans?q=chocolate', { token: me });
  check('búsqueda por nombre en el historial', search.json?.total >= 1);
  const favDel = await api('DELETE', `/favorites/${productId}`, { token: me });
  check('DELETE /favorites/{id} = 204', favDel.status === 204);
  const favDel2 = await api('DELETE', `/favorites/${productId}`, { token: me });
  check('quitar un favorito inexistente = 404', favDel2.status === 404);
  const scanDel = await api('DELETE', `/scans/${scan.json.id}`, { token: me });
  check('DELETE /scans/{id} = 204', scanDel.status === 204);

  // --------------------------------------------------------------------------------
  section('Listas de compras');
  const list = await api('POST', '/lists', { token: me, body: { name: 'Lista de prueba' } });
  check('POST /lists = 201 con itemCount 0', list.status === 201 && list.json.itemCount === 0);
  const listId = list.json.id;
  const addBc = await api('POST', `/lists/${listId}/items`, { token: me, body: { barcode: SEED_BARCODE } });
  check('agregar por código = 201 con product y nutriscore', addBc.status === 201 && addBc.json.product?.nutriscore === 'D' && addBc.json.quantity === 1);
  const addAgain = await api('POST', `/lists/${listId}/items`, { token: me, body: { barcode: SEED_BARCODE } });
  check('agregar el mismo producto = 200 y suma la cantidad', addAgain.status === 200 && addAgain.json.quantity === 2);
  const addName = await api('POST', `/lists/${listId}/items`, { token: me, body: { name: 'Plátanos', quantity: 6 } });
  check('agregar por nombre = 201 con product null', addName.status === 201 && addName.json.product === null && addName.json.quantity === 6);
  const addNone = await api('POST', `/lists/${listId}/items`, { token: me, body: {} });
  check('agregar sin barcode ni name = 400', addNone.status === 400);

  const checkItem = await api('PATCH', `/lists/${listId}/items/${addName.json.id}`, { token: me, body: { isChecked: true } });
  check('marcar como comprado = 200 con isChecked true', checkItem.status === 200 && checkItem.json.isChecked === true);
  const badQty = await api('PATCH', `/lists/${listId}/items/${addName.json.id}`, { token: me, body: { quantity: 0 } });
  check('cantidad 0 = 400', badQty.status === 400);
  const detail = await api('GET', `/lists/${listId}`, { token: me });
  check('GET /lists/{id} = items, itemCount y checkedCount',
    detail.json?.items?.length === 2 && detail.json.itemCount === 2 && detail.json.checkedCount === 1 &&
      detail.json.items[1].isChecked === true);
  const lists = await api('GET', '/lists', { token: me });
  check('GET /lists = {data:[...]}', lists.status === 200 && lists.json.data.some((l) => l.id === listId));
  const foreign = await api('GET', '/lists/1', { token: me });
  check('la lista de otro usuario = 404 (no se revela)', foreign.status === 404);
  const clearChecked = await api('DELETE', `/lists/${listId}/items?checked=true`, { token: me });
  check('DELETE items?checked=true = 204', clearChecked.status === 204);
  const afterClear = await api('GET', `/lists/${listId}`, { token: me });
  check('quedó solo el artículo pendiente', afterClear.json?.items?.length === 1);
  const rename = await api('PUT', `/lists/${listId}`, { token: me, body: { name: 'Renombrada' } });
  check('PUT /lists/{id} renombra', rename.status === 200 && rename.json.name === 'Renombrada');
  const listDel = await api('DELETE', `/lists/${listId}`, { token: me });
  check('DELETE /lists/{id} = 204', listDel.status === 204);

  // --------------------------------------------------------------------------------
  section('Reportes y moderación (proceso 3)');
  const tooShort = await api('POST', '/reports', { token: me, body: { productId, type: 'wrong_nutrition', description: 'mal' } });
  check('reporte con descripción corta = 400', tooShort.status === 400);
  const rep = await api('POST', '/reports', {
    token: me,
    body: { productId, type: 'wrong_nutrition', description: 'Los azúcares no coinciden con la etiqueta.' },
  });
  check('POST /reports = 201 pending', rep.status === 201 && rep.json.status === 'pending');
  const reportId = rep.json.id;
  const mine = await api('GET', '/reports/mine', { token: me });
  check('GET /reports/mine incluye product.name', mine.json?.data?.some((r) => r.id === reportId && !!r.product?.name));
  const userReports = await api('GET', '/reports', { token: me });
  check('user en GET /reports = 403', userReports.status === 403);

  const inbox = await api('GET', '/reports?status=pending', { token: adminToken });
  const inboxItem = inbox.json?.data?.find((r) => r.id === reportId);
  check('admin ve el reporte con product y user', !!inboxItem?.user?.email && inboxItem.product?.barcode === SEED_BARCODE);
  const resolveNoReply = await api('PATCH', `/reports/${reportId}/resolve`, { token: adminToken, body: { status: 'resolved', adminResponse: '' } });
  check('resolver sin respuesta = 400', resolveNoReply.status === 400);
  const resolve = await api('PATCH', `/reports/${reportId}/resolve`, {
    token: adminToken,
    body: { status: 'resolved', adminResponse: 'Corregimos el valor de azúcares.', productChanges: { sugars100g: 52 } },
  });
  check('PATCH /reports/{id}/resolve = 200', resolve.status === 200 && resolve.json.status === 'resolved');
  const resolveTwice = await api('PATCH', `/reports/${reportId}/resolve`, { token: adminToken, body: { status: 'rejected', adminResponse: 'x' } });
  check('resolver dos veces = 409 REPORT_ALREADY_CLOSED', resolveTwice.status === 409 && errorCode(resolveTwice) === 'REPORT_ALREADY_CLOSED');
  const corrected = await api('GET', `/products/barcode/${SEED_BARCODE}`, { token: me });
  check('el producto quedó corregido (azúcares 52)', corrected.json?.nutrition?.sugars100g === 52);
  const mineAfter = await api('GET', '/reports/mine', { token: me });
  check('el usuario ve el estado resolved y la respuesta',
    mineAfter.json?.data?.find((r) => r.id === reportId)?.adminResponse === 'Corregimos el valor de azúcares.');

  const notifs = await api('GET', '/notifications', { token: me });
  const notif = notifs.json?.data?.find((n) => n.type === 'report_resolved');
  check('el usuario recibió la notificación con refId y barcode',
    !!notif && notif.refId === reportId && notif.barcode === SEED_BARCODE && notif.isRead === false, JSON.stringify(notif));
  const read = await api('PATCH', `/notifications/${notif?.id}/read`, { token: me });
  check('PATCH /notifications/{id}/read = isRead true', read.status === 200 && read.json.isRead === true);
  const notifDel = await api('DELETE', `/notifications/${notif?.id}`, { token: me });
  check('DELETE /notifications/{id} = 204', notifDel.status === 204);
  // Restaura el valor original del producto sembrado.
  await api('PATCH', `/reports/${(await api('POST', '/reports', { token: me, body: { productId, type: 'other', description: 'Restaurar valores originales' } })).json.id}/resolve`,
    { token: adminToken, body: { status: 'resolved', adminResponse: 'Restaurado', productChanges: { sugars100g: 56 } } });
  const reportDel = await api('DELETE', `/reports/${reportId}`, { token: adminToken });
  check('DELETE /reports/{id} (admin) = 204', reportDel.status === 204);

  // --------------------------------------------------------------------------------
  section('Contáctame');
  const contactBad = await api('POST', '/contact', { body: { name: 'A', email: 'no', subject: '', message: 'x' } });
  check('formulario inválido = 400', contactBad.status === 400);
  const contact = await api('POST', '/contact', {
    body: { name: 'Visitante', email: 'visita@correo.com', subject: 'Sugerencia', message: 'Me gustaría ver los alérgenos.' },
  });
  check('POST /contact sin sesión = 201 status new', contact.status === 201 && contact.json.status === 'new');
  const msgs = await api('GET', '/contact?status=new', { token: adminToken });
  check('admin ve el mensaje', msgs.json?.data?.some((m) => m.id === contact.json.id));
  const answered = await api('PATCH', `/contact/${contact.json.id}`, { token: adminToken, body: { status: 'answered', adminResponse: 'Gracias.' } });
  check('PATCH /contact/{id} = answered', answered.status === 200 && answered.json.status === 'answered' && answered.json.adminResponse === 'Gracias.');
  const userContact = await api('GET', '/contact', { token: userToken });
  check('user en GET /contact = 403', userContact.status === 403);
  const msgDel = await api('DELETE', `/contact/${contact.json.id}`, { token: adminToken });
  check('DELETE /contact/{id} = 204', msgDel.status === 204);

  // --------------------------------------------------------------------------------
  section('Administración: usuarios, productos, alertas');
  const stats = await api('GET', '/admin/stats', { token: adminToken });
  check('GET /admin/stats con totales y topProducts',
    stats.status === 200 && typeof stats.json.totalUsers === 'number' && Array.isArray(stats.json.topProducts));

  const newAdminUser = await api('POST', '/admin/users', {
    token: adminToken,
    body: { name: 'Creado por admin', email: `creado${unique}@scanf.test`, password: 'secreto1', role: 'user' },
  });
  check('POST /admin/users = 201 con isActive', newAdminUser.status === 201 && newAdminUser.json.isActive === true);
  const created = newAdminUser.json;
  const createdToken = (await login({ email: created.email, password: 'secreto1' })).token;
  const users = await api('GET', `/admin/users?q=${unique}`, { token: adminToken });
  check('GET /admin/users?q= filtra', users.json?.data?.some((u) => u.id === created.id));
  const selfEdit = await api('PATCH', `/admin/users/${adminLogin.response.json.user.id}`, { token: adminToken, body: { isActive: false } });
  check('el admin no puede modificarse a sí mismo = 400 CANNOT_MODIFY_SELF', selfEdit.status === 400 && errorCode(selfEdit) === 'CANNOT_MODIFY_SELF');
  const disable = await api('PATCH', `/admin/users/${created.id}`, { token: adminToken, body: { isActive: false } });
  check('desactivar cuenta = 200 isActive false', disable.status === 200 && disable.json.isActive === false);
  const disabledLogin = await api('POST', '/auth/login', { body: { email: created.email, password: 'secreto1' } });
  check('cuenta desactivada no inicia sesión = 403 ACCOUNT_DISABLED', disabledLogin.status === 403 && errorCode(disabledLogin) === 'ACCOUNT_DISABLED');
  const oldToken = await api('GET', '/users/me', { token: createdToken });
  check('su token anterior deja de funcionar = 401', oldToken.status === 401);
  const userDel = await api('DELETE', `/admin/users/${created.id}`, { token: adminToken });
  check('DELETE /admin/users/{id} = 204', userDel.status === 204);

  const barcode = `99${unique}`.padEnd(13, '1').slice(0, 13);
  const newProduct = await api('POST', '/products', {
    token: adminToken,
    body: { barcode, name: 'Producto de prueba', brand: 'Marca', quantity: '1 kg', nutriscore: 'B', novaGroup: 2, nutrition: { calories100g: 120, sugars100g: 3 }, ingredients: 'Agua' },
  });
  check('POST /products = 201', newProduct.status === 201 && newProduct.json.nutriscore === 'B');
  const dupProduct = await api('POST', '/products', { token: adminToken, body: { barcode, name: 'Otro' } });
  check('código repetido = 409', dupProduct.status === 409);
  const userCreate = await api('POST', '/products', { token: userToken, body: { barcode: '1234567890128', name: 'No debe crearse' } });
  check('user crea producto = 403', userCreate.status === 403);
  const edited = await api('PUT', `/products/${newProduct.json.id}`, { token: adminToken, body: { barcode, name: 'Producto editado', nutrition: { fat100g: 9.5 } } });
  check('PUT /products/{id} = 200', edited.status === 200 && edited.json.name === 'Producto editado' && edited.json.nutrition.fat100g === 9.5);
  const listProducts = await api('GET', '/products?q=editado', { token: adminToken });
  check('GET /products?q= (admin) = {data}', listProducts.json?.data?.some((x) => x.id === newProduct.json.id));
  const delProduct = await api('DELETE', `/products/${newProduct.json.id}`, { token: adminToken });
  check('DELETE /products/{id} = 204', delProduct.status === 204);

  const alert = await api('POST', '/admin/notifications', { token: adminToken, body: { title: 'Prueba', body: 'Alerta de prueba', barcode: SEED_BARCODE } });
  check('alerta por producto = 202', alert.status === 202);
  const alertBad = await api('POST', '/admin/notifications', { token: adminToken, body: { title: '', body: '' } });
  check('alerta sin título = 400', alertBad.status === 400);
  const alertUnknown = await api('POST', '/admin/notifications', { token: adminToken, body: { title: 'x', body: 'y', barcode: '1111111111116' } });
  check('alerta de un producto inexistente = 404', alertUnknown.status === 404);

  // --------------------------------------------------------------------------------
  section('Avisos útiles (bandeja de notificaciones)');
  // Los avisos se envían en segundo plano después de responder: se espera a que aparezcan.
  const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
  const bandeja = async (token) => (await api('GET', '/notifications', { token })).json?.data ?? [];
  const waitUntil = async (condition, ms = 5000) => {
    const end = Date.now() + ms;
    while (Date.now() < end) {
      if (await condition()) return true;
      await sleep(250);
    }
    return false;
  };
  const count = async (token, predicate) => (await bandeja(token)).filter(predicate).length;

  // 1) El admin responde un mensaje de Contáctame enviado con sesión -> el usuario recibe la respuesta
  const myContact = await api('POST', '/contact', {
    token: me,
    body: { name: 'Ana', email, subject: 'Duda de prueba', message: 'Quisiera saber más sobre los alérgenos.' },
  });
  const isReply = (n) => n.title === 'Respondimos a tu mensaje';
  await api('PATCH', `/contact/${myContact.json.id}`, {
    token: adminToken, body: { status: 'answered', adminResponse: 'Claro, pronto habrá filtro de alérgenos.' },
  });
  check('responder un Contáctame hecho con sesión avisa al usuario',
    await waitUntil(async () => (await count(me, isReply)) === 1));
  const replyNotif = (await bandeja(me)).find(isReply);
  check('el aviso trae la respuesta y es de tipo system', replyNotif?.type === 'system' && replyNotif.body.includes('filtro de alérgenos'), JSON.stringify(replyNotif));
  await api('PATCH', `/contact/${myContact.json.id}`, { token: adminToken, body: { status: 'answered', adminResponse: 'Claro, pronto habrá filtro de alérgenos.' } });
  await sleep(1200);
  check('guardar la MISMA respuesta otra vez no duplica el aviso', (await count(me, isReply)) === 1);
  await api('DELETE', `/contact/${myContact.json.id}`, { token: adminToken });

  const anonContact = await api('POST', '/contact', { body: { name: 'Anónimo', email: 'anon@correo.com', subject: 'Sin sesión', message: 'Mensaje enviado sin iniciar sesión.' } });
  const anonReply = await api('PATCH', `/contact/${anonContact.json.id}`, { token: adminToken, body: { status: 'answered', adminResponse: 'Gracias por escribir.' } });
  check('responder un mensaje sin sesión funciona (no hay a quién avisar)', anonReply.status === 200);
  await api('DELETE', `/contact/${anonContact.json.id}`, { token: adminToken });

  // 2) Cambia la información de un producto -> avisa a quienes lo tienen en favoritos
  const otherEmail = `otro${unique}@scanf.test`;
  await api('POST', '/auth/register', { body: { name: 'Otro Usuario', email: otherEmail, password: 'secreto1' } });
  const other = (await login({ email: otherEmail, password: 'secreto1' })).token;
  const pBarcode = `77${unique}`.padEnd(13, '3').slice(0, 13);
  const base = { barcode: pBarcode, name: 'Producto para avisos', nutriscore: 'C', novaGroup: 3, nutrition: { calories100g: 200, sugars100g: 10 } };
  const prodP = await api('POST', '/products', { token: adminToken, body: base });
  const pid = prodP.json.id;
  for (const token of [me, other]) {
    await api('POST', '/scans', { token, body: { barcode: pBarcode } });
    await api('POST', '/favorites', { token, body: { productId: pid } });
  }
  const isUpdate = (n) => n.title === 'Actualizamos un producto que te gusta' && n.barcode === pBarcode;

  await api('PUT', `/products/${pid}`, { token: adminToken, body: { ...base, name: 'Producto para avisos (renombrado)' } });
  await sleep(1500);
  check('editar solo el nombre NO avisa a favoritos', (await count(me, isUpdate)) === 0);

  await api('PUT', `/products/${pid}`, { token: adminToken, body: { ...base, nutriscore: 'B', nutrition: { calories100g: 200, sugars100g: 6 } } });
  check('cambiar valores nutricionales avisa a quien lo tiene en favoritos',
    await waitUntil(async () => (await count(me, isUpdate)) === 1 && (await count(other, isUpdate)) === 1));
  const updNotif = (await bandeja(me)).find(isUpdate);
  check("el aviso es product_alert con refId del producto y su código", updNotif?.type === "product_alert" && updNotif.refId === pid && updNotif.barcode === pBarcode, JSON.stringify(updNotif));

  // 3) Reporte resuelto con correcciones: avisa al que reportó (su propio aviso) y a los demás favoritos
  const rep2 = await api('POST', '/reports', {
    token: me, body: { productId: pid, type: 'wrong_nutrition', description: 'Las calorías no coinciden con la etiqueta.' },
  });
  await api('PATCH', `/reports/${rep2.json.id}/resolve`, {
    token: adminToken, body: { status: 'resolved', adminResponse: 'Corregido, gracias.', productChanges: { calories100g: 150 } },
  });
  check('quien NO reportó recibe el aviso de producto actualizado',
    await waitUntil(async () => (await count(other, isUpdate)) === 2));
  check('quien reportó recibe su aviso de reporte y NO el de producto actualizado',
    (await count(me, (n) => n.type === 'report_resolved')) >= 1 && (await count(me, isUpdate)) === 1);

  // 4) Rechazar un reporte no toca el producto -> no avisa a favoritos
  const rep3 = await api('POST', '/reports', { token: me, body: { productId: pid, type: 'other', description: 'Reporte que será rechazado.' } });
  await api('PATCH', `/reports/${rep3.json.id}/resolve`, { token: adminToken, body: { status: 'rejected', adminResponse: 'No procede.', productChanges: { calories100g: 1 } } });
  await sleep(1500);
  check('rechazar un reporte no avisa a favoritos ni cambia el producto',
    (await count(other, isUpdate)) === 2 && (await api('GET', `/products/${pid}`, { token: me })).json?.nutrition?.calories100g === 150);

  const delP = await api('DELETE', `/products/${pid}`, { token: adminToken });
  check('limpieza del producto de prueba = 204', delP.status === 204);
  check('limpieza del segundo usuario = 204', (await api('DELETE', '/users/me', { token: other })).status === 204);

  // --------------------------------------------------------------------------------
  section('Limpieza');
  const cleanup = await api('DELETE', '/users/me', { token: me });
  check('DELETE /users/me (usuario de prueba) = 204', cleanup.status === 204);
  // Borra las alertas de prueba que recibió el usuario sembrado.
  const seeded = await api('GET', '/notifications', { token: userToken });
  for (const n of seeded.json?.data ?? []) {
    if (n.title === 'Prueba' || n.title === 'Revisamos tu reporte') await api('DELETE', `/notifications/${n.id}`, { token: userToken });
  }

  console.log(`\nResultado: ${passed} correctas, ${failed} con fallos`);
  process.exit(failed === 0 ? 0 : 1);
}

main().catch((error) => {
  console.error('\nLa prueba se detuvo por un error:', error);
  process.exit(1);
});
