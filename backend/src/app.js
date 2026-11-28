import express from 'express';
import helmet from 'helmet';
import swaggerUi from 'swagger-ui-express';
import { openApiSpec } from './docs/openapi.js';
import { errorHandler, notFoundHandler } from './errors.js';
import { adminRouter } from './routes/admin.js';
import { authRouter } from './routes/auth.js';
import { contactRouter } from './routes/contact.js';
import { devicesRouter } from './routes/devices.js';
import { favoritesRouter } from './routes/favorites.js';
import { healthRouter } from './routes/health.js';
import { listsRouter } from './routes/lists.js';
import { notificationsRouter } from './routes/notifications.js';
import { productsRouter } from './routes/products.js';
import { reportsRouter } from './routes/reports.js';
import { scansRouter } from './routes/scans.js';
import { usersRouter } from './routes/users.js';

export function createApp() {
  const app = express();
  app.disable('x-powered-by');
  // Detrás de Nginx: toma la IP real del cliente (rate limit) y el protocolo HTTPS.
  app.set('trust proxy', 1);

  // Documentación interactiva (Swagger UI). Va antes de helmet porque usa scripts propios.
  app.use('/api/docs', swaggerUi.serve, swaggerUi.setup(openApiSpec, { customSiteTitle: 'ScanF API' }));
  app.get('/api/openapi.json', (req, res) => res.json(openApiSpec));

  app.use(helmet());
  app.use(express.json({ limit: '100kb' }));

  app.use((req, res, next) => {
    const started = Date.now();
    res.on('finish', () => {
      console.log(`${req.method} ${req.originalUrl} ${res.statusCode} ${Date.now() - started}ms`);
    });
    next();
  });

  const api = express.Router();
  api.use('/health', healthRouter);
  api.use('/auth', authRouter);
  api.use('/users', usersRouter);
  api.use('/devices', devicesRouter);
  api.use('/products', productsRouter);
  api.use('/scans', scansRouter);
  api.use('/favorites', favoritesRouter);
  api.use('/lists', listsRouter);
  api.use('/reports', reportsRouter);
  api.use('/notifications', notificationsRouter);
  api.use('/contact', contactRouter);
  api.use('/admin', adminRouter);

  app.use('/api/v1', api);
  app.use(notFoundHandler);
  app.use(errorHandler);
  return app;
}
