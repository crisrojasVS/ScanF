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
