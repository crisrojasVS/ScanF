import { createApp } from './app.js';
import { config } from './config.js';
import { pool } from './db.js';
import { initPush } from './services/push.js';

initPush();

const app = createApp();
const server = app.listen(config.port, () => {
  console.log(`ScanF API escuchando en el puerto ${config.port} (${config.env})`);
});

// Cierre ordenado (PM2 / systemd envían SIGTERM al reiniciar).
async function shutdown(signal) {
  console.log(`${signal} recibido: cerrando...`);
  server.close(async () => {
    await pool.end();
    process.exit(0);
  });
  setTimeout(() => process.exit(1), 10_000).unref();
}
process.on('SIGTERM', () => shutdown('SIGTERM'));
process.on('SIGINT', () => shutdown('SIGINT'));

process.on('unhandledRejection', (reason) => console.error('[unhandledRejection]', reason));
