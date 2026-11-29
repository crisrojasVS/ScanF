import { readFileSync } from 'node:fs';
import { cert, getApps, initializeApp } from 'firebase-admin/app';
import { getMessaging } from 'firebase-admin/messaging';
import { config } from '../config.js';
import { execute, query } from '../db.js';

let messaging = null;

/** Inicializa Firebase Admin SDK si hay cuenta de servicio configurada. */
export function initPush() {
  if (messaging) return true;
  const path = config.firebaseCredentialsPath;
  if (!path) {
    console.warn('[push] GOOGLE_APPLICATION_CREDENTIALS vacío: las notificaciones push están desactivadas');
    return false;
  }
  try {
    const credentials = JSON.parse(readFileSync(path, 'utf8'));
    const app = getApps()[0] ?? initializeApp({ credential: cert(credentials) });
    messaging = getMessaging(app);
    console.log('[push] Firebase Admin SDK listo');
    return true;
  } catch (error) {
    console.error('[push] No se pudo iniciar Firebase Admin SDK:', error.message);
    return false;
  }
}

export const pushEnabled = () => messaging !== null;

const INVALID_TOKEN_CODES = new Set([
  'messaging/registration-token-not-registered',
  'messaging/invalid-registration-token',
  'messaging/invalid-argument',
]);

/**
 * Envía un push SOLO de tipo "data" (title, body, type, refId, barcode) a todos los
 * dispositivos de los usuarios indicados. La app lo muestra en su propio canal y,
 * al tocarlo, abre la pantalla correspondiente. Nunca lanza: un fallo de FCM no
 * debe tumbar la operación de negocio que lo originó.
 */
export async function sendPushToUsers(userIds, { title, body, type, refId = '', barcode = '' }) {
  if (userIds.length === 0) return { sent: 0, failed: 0 };
  if (!messaging) {
    // Sin Firebase configurado el aviso igual queda en la bandeja; aquí solo se deja constancia.
    console.log(`[push] omitido (Firebase no configurado): type=${type} usuarios=${userIds.length}`);
    return { sent: 0, failed: 0 };
  }

  try {
    const rows = await query('SELECT fcm_token FROM device_tokens WHERE user_id IN (?)', [userIds]);
    const tokens = rows.map((r) => r.fcm_token);
    if (tokens.length === 0) return { sent: 0, failed: 0 };

    const data = {
      title: String(title),
      body: String(body),
      type: String(type),
      refId: String(refId ?? ''),
      barcode: String(barcode ?? ''),
    };

    let sent = 0;
    let failed = 0;
    const invalid = [];

    for (let i = 0; i < tokens.length; i += 500) {
      const chunk = tokens.slice(i, i + 500);
      const result = await messaging.sendEachForMulticast({
        tokens: chunk,
        data,
        android: { priority: 'high' },
      });
      sent += result.successCount;
      failed += result.failureCount;
      result.responses.forEach((response, index) => {
        if (!response.success && INVALID_TOKEN_CODES.has(response.error?.code)) {
          invalid.push(chunk[index]);
        }
      });
    }

    // Tokens que FCM ya no reconoce se eliminan para no seguir intentando.
    if (invalid.length > 0) {
      await execute('DELETE FROM device_tokens WHERE fcm_token IN (?)', [invalid]);
    }
    return { sent, failed };
  } catch (error) {
    console.error('[push] Error al enviar:', error.message);
    return { sent: 0, failed: userIds.length };
  }
}
