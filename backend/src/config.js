import 'dotenv/config';

const env = process.env;

function required(name) {
  const value = env[name];
  if (!value) throw new Error(`Falta la variable de entorno ${name} (revisa tu archivo .env)`);
  return value;
}

export const config = {
  env: env.NODE_ENV ?? 'development',
  port: Number(env.PORT ?? 3000),

  db: {
    host: env.DB_HOST ?? '127.0.0.1',
    port: Number(env.DB_PORT ?? 3306),
    user: required('DB_USER'),
    password: env.DB_PASSWORD ?? '',
    database: env.DB_NAME ?? 'scanf_db',
  },

  jwt: {
    secret: required('JWT_SECRET'),
    expiresInSeconds: Number(env.JWT_EXPIRES_SECONDS ?? 86400),
  },

  firebaseCredentialsPath: env.GOOGLE_APPLICATION_CREDENTIALS || null,
  offUserAgent: env.OFF_USER_AGENT ?? 'ScanF/1.0',
  rateLimitEnabled: env.DISABLE_RATE_LIMIT !== 'true',
};

if (config.jwt.secret.length < 16) {
  throw new Error('JWT_SECRET es demasiado corto: usa al menos 32 caracteres aleatorios');
}
