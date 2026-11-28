#!/usr/bin/env bash
# =====================================================================
#  ScanF API - instalación en una instancia EC2 con Ubuntu 22.04 / 24.04
#
#  Instala Node.js 20, MySQL, Nginx, PM2 y Certbot; crea la base de datos,
#  configura HTTPS (Let's Encrypt) y deja la API corriendo con PM2.
#
#  Uso (desde la carpeta de la API ya subida al servidor):
#     DOMAIN=scanf-api.duckdns.org EMAIL=tu@correo.com \
#        bash deploy/setup-server.sh ~/scanf_database.sql
#
#  Es seguro volver a ejecutarlo: no borra la base si ya existe y conserva el .env.
#  Los secretos (contraseña de MySQL y JWT_SECRET) se generan al azar y solo
#  quedan en el archivo .env del servidor (permisos 600).
# =====================================================================
set -euo pipefail

DOMAIN="${DOMAIN:?Falta DOMAIN (ej. DOMAIN=scanf-api.duckdns.org)}"
EMAIL="${EMAIL:?Falta EMAIL (para los avisos del certificado HTTPS)}"
SQL_FILE="${1:-}"
APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DB_NAME="scanf_db"
DB_USER="scanf_api"

log() { printf '\n\033[1;32m==> %s\033[0m\n' "$*"; }

if [[ $EUID -eq 0 ]]; then
  echo "Ejecuta este script con tu usuario normal (ubuntu), no como root: usa sudo internamente." >&2
  exit 1
fi

log "1/7 Paquetes del sistema"
sudo apt-get update -y
sudo apt-get install -y curl ca-certificates gnupg openssl nginx mysql-server certbot python3-certbot-nginx

log "2/7 Node.js 20 y PM2"
if ! command -v node >/dev/null || [[ "$(node -v | cut -d. -f1 | tr -d v)" -lt 20 ]]; then
  curl -fsSL https://deb.nodesource.com/setup_20.x | sudo -E bash -
  sudo apt-get install -y nodejs
fi
sudo npm install -g pm2

log "3/7 Dependencias de la API"
cd "$APP_DIR"
npm ci --omit=dev || npm install --omit=dev

log "4/7 Archivo .env con secretos aleatorios"
if [[ ! -f .env ]]; then
  DB_PASSWORD="$(openssl rand -hex 16)"
  JWT_SECRET="$(openssl rand -hex 32)"
  cp .env.example .env
  sed -i "s|^DB_PASSWORD=.*|DB_PASSWORD=${DB_PASSWORD}|" .env
  sed -i "s|^JWT_SECRET=.*|JWT_SECRET=${JWT_SECRET}|" .env
  sed -i "s|^NODE_ENV=.*|NODE_ENV=production|" .env
  chmod 600 .env
  echo ".env creado (permisos 600)."
else
  echo ".env ya existe: se conserva."
fi
DB_PASSWORD="$(grep '^DB_PASSWORD=' .env | cut -d= -f2-)"

log "5/7 Base de datos MySQL"
sudo systemctl enable --now mysql
if sudo mysql -N -e "SHOW DATABASES LIKE '${DB_NAME}'" | grep -q "${DB_NAME}"; then
  echo "La base ${DB_NAME} ya existe: NO se importa el SQL (el script borraría los datos)."
elif [[ -n "$SQL_FILE" && -f "$SQL_FILE" ]]; then
  sudo mysql --default-character-set=utf8mb4 < "$SQL_FILE"
  echo "Base importada desde ${SQL_FILE}."
else
  echo "No se encontró el archivo SQL. Pásalo como argumento: bash deploy/setup-server.sh ~/scanf_database.sql" >&2
  exit 1
fi
# Usuario de la API con permisos mínimos y solo desde el propio servidor.
sudo mysql -e "CREATE USER IF NOT EXISTS '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
               ALTER USER '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
               GRANT SELECT, INSERT, UPDATE, DELETE ON ${DB_NAME}.* TO '${DB_USER}'@'localhost';
               FLUSH PRIVILEGES;"

log "6/7 API con PM2 (arranca sola al reiniciar el servidor)"
pm2 startOrRestart ecosystem.config.cjs --update-env
pm2 save
sudo env PATH="$PATH:/usr/bin" pm2 startup systemd -u "$USER" --hp "$HOME" >/dev/null

log "7/7 Nginx + HTTPS (Let's Encrypt) para ${DOMAIN}"
sed "s/__DOMAIN__/${DOMAIN}/g" deploy/nginx-scanf.conf | sudo tee /etc/nginx/sites-available/scanf >/dev/null
sudo ln -sf /etc/nginx/sites-available/scanf /etc/nginx/sites-enabled/scanf
sudo rm -f /etc/nginx/sites-enabled/default
sudo nginx -t
sudo systemctl reload nginx
sudo certbot --nginx -d "$DOMAIN" --non-interactive --agree-tos -m "$EMAIL" --redirect

log "Listo"
sleep 2
echo "Salud de la API:"
curl -s "https://${DOMAIN}/api/v1/health" || true
echo
echo
echo "URL base para la app:    https://${DOMAIN}/api/v1/"
echo "Documentación Swagger:   https://${DOMAIN}/api/docs"
echo "Siguientes pasos: cambia las contraseñas de prueba y agrega la cuenta de servicio de Firebase (ver DEPLOY.md)."
