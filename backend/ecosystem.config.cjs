// Configuración de PM2 (administrador de procesos). El .env se lee desde esta carpeta.
module.exports = {
  apps: [
    {
      name: 'scanf-api',
      script: 'src/server.js',
      cwd: __dirname,
      instances: 1,
      autorestart: true,
      max_memory_restart: '300M',
      env: { NODE_ENV: 'production' },
    },
  ],
};
