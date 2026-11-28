import { Router } from 'express';
import { query } from '../db.js';
import { pushEnabled } from '../services/push.js';

export const healthRouter = Router();

/** Estado de la API y de la conexión a MySQL (para monitoreo). */
healthRouter.get('/', async (req, res) => {
  try {
    await query('SELECT 1');
    res.json({ status: 'ok', db: 'up', push: pushEnabled() ? 'enabled' : 'disabled' });
  } catch (error) {
    console.error('[health]', error.message);
    res.status(503).json({ status: 'error', db: 'down' });
  }
});
