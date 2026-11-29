import { query } from '../db.js';
import { sendPushToUsers } from './push.js';

/** Recorta el texto para que quepa en el push y en la bandeja. */
export const clip = (text, max) => {
  const value = String(text ?? '').trim();
  return value.length > max ? `${value.slice(0, max - 1)}…` : value;
};

/**
 * Guarda una notificación en la bandeja de cada usuario (tabla `notifications`).
 * Recibe una conexión para poder usarse dentro de una transacción.
 */
export async function insertNotifications(connection, userIds, { title, body, type, refId = null }) {
  if (userIds.length === 0) return;
  const values = userIds.map((userId) => [
    userId,
    String(title).slice(0, 120),
    String(body).slice(0, 300),
    type,
    refId,
  ]);
  await connection.query(
    'INSERT INTO notifications (user_id, title, body, type, ref_id) VALUES ?',
    [values],
  );
}

/** Un fallo al avisar nunca debe romper la operación de negocio que lo originó. */
async function safely(label, work) {
  try {
    await work();
  } catch (error) {
    console.error(`[notify] ${label}:`, error.message);
  }
}

/**
 * Avisa por push a todos los administradores activos (p. ej. nuevo reporte o mensaje).
 * No se guarda en la bandeja: los administradores no tienen pantalla de notificaciones.
 */
export function notifyAdmins({ title, body, type, refId = '', barcode = '' }) {
  return safely('administradores', async () => {
    const rows = await query("SELECT id FROM users WHERE role = 'admin' AND is_active = 1");
    await sendPushToUsers(
      rows.map((r) => r.id),
      { title, body, type, refId, barcode },
    );
  });
}

/**
 * Guarda el aviso en la bandeja de los usuarios y lo envía por push.
 * `inboxType` debe ser un valor del ENUM de la tabla (report_resolved | product_alert | system);
 * `pushType` es el que lee la app para decidir a qué pantalla ir (por defecto el mismo).
 */
export function notifyUsers(userIds, { title, body, inboxType, pushType = inboxType, refId = null, barcode = '' }) {
  return safely('usuarios', async () => {
    if (userIds.length === 0) return;
    const values = userIds.map((userId) => [
      userId,
      String(title).slice(0, 120),
      String(body).slice(0, 300),
      inboxType,
      refId,
    ]);
    await query('INSERT INTO notifications (user_id, title, body, type, ref_id) VALUES ?', [values]);
    await sendPushToUsers(userIds, { title, body: clip(body, 300), type: pushType, refId: refId ?? '', barcode });
  });
}

/**
 * Avisa a quienes tienen el producto en favoritos de que su información cambió.
 * `excludeUserIds`: quienes ya recibieron otro aviso por el mismo cambio (p. ej. quien hizo el reporte).
 */
export function notifyFavoriteHolders(productId, { name, barcode, excludeUserIds = [] }) {
  return safely('favoritos', async () => {
    const rows = await query(
      `SELECT DISTINCT f.user_id AS id
       FROM favorites f JOIN users u ON u.id = f.user_id
       WHERE f.product_id = ? AND u.is_active = 1 AND u.role = 'user'`,
      [productId],
    );
    const userIds = rows.map((r) => r.id).filter((id) => !excludeUserIds.includes(id));
    await notifyUsers(userIds, {
      title: 'Actualizamos un producto que te gusta',
      body: `${name}: actualizamos su información nutricional.`,
      inboxType: 'product_alert',
      refId: productId,
      barcode,
    });
  });
}
