# Despliegue de la API de ScanF en AWS EC2

Guía paso a paso para dejar la API (Node.js) y su base de datos (MySQL) en **una sola instancia EC2**,
detrás de **HTTPS**. Todo lo necesario está dentro de esta carpeta (`ScanFAPI`): la API, la base de datos
(`database/scanf_database.sql`) y los scripts. Tiempo estimado: 30–40 minutos.

```
App Android ──HTTPS──► Nginx :443 ──► Node (PM2) :3000 ──► MySQL :3306 (solo local)
                       (Let's Encrypt)
```

> Los secretos (contraseña de MySQL, `JWT_SECRET`, cuenta de servicio de Firebase) **solo viven en el servidor**.
> Nunca los subas a Git ni los pegues en la app.

---

## 0. Lo que necesitas

- Cuenta de AWS (el nivel gratuito alcanza para esto).
- Esta carpeta `ScanFAPI` completa.
- Un subdominio gratuito de [DuckDNS](https://www.duckdns.org) (o un dominio propio) para tener HTTPS.
- _(Para notificaciones push)_ un proyecto de Firebase.

## 1. Crear la instancia EC2

En la consola de AWS → **EC2 → Launch instance**:

| Campo | Valor |
|---|---|
| Nombre | `scanf-api` |
| Imagen (AMI) | **Ubuntu Server 22.04 LTS** (o 24.04) |
| Tipo | `t3.micro` / `t2.micro` (nivel gratuito) |
| Par de claves | Crea uno nuevo (`scanf-key`) y **descarga el `.pem`** (solo se descarga una vez) |
| Almacenamiento | 16 GB gp3 |

**Grupo de seguridad (firewall)** — reglas de entrada:

| Puerto | Origen | Para qué |
|---|---|---|
| 22 (SSH) | **Mi IP** | Administrar el servidor |
| 80 (HTTP) | Cualquiera | Certificado y redirección a HTTPS |
| 443 (HTTPS) | Cualquiera | La app |

**No abras** el 3306 (MySQL) ni el 3000 (Node): solo se usan dentro del servidor.

Después, en **EC2 → Elastic IPs → Allocate** y **Associate** a la instancia. Así la IP no cambia al reiniciar.

## 2. Apuntar el subdominio a la instancia

En DuckDNS crea un subdominio (por ejemplo `scanf-api`) y en el campo **current ip** pon la **Elastic IP**.
Tu API quedará en `https://scanf-api.duckdns.org`.

Comprueba que resuelve (en PowerShell): `nslookup scanf-api.duckdns.org`

## 3. Subir la carpeta al servidor

Desde tu computadora (PowerShell). Cambia la ruta del `.pem` y la IP:

```powershell
cd C:\Users\crist\OneDrive\Escritorio

# Empaqueta la carpeta completa sin node_modules ni secretos
tar -czf scanf-api.tgz --exclude=node_modules --exclude=.env --exclude=secrets -C ScanFAPI .

scp -i C:\ruta\scanf-key.pem scanf-api.tgz ubuntu@TU_ELASTIC_IP:~
```

> Si Windows se queja de permisos del `.pem`, en Propiedades → Seguridad deja solo tu usuario con lectura.

## 4. Instalar todo con un solo comando

```powershell
ssh -i C:\ruta\scanf-key.pem ubuntu@TU_ELASTIC_IP
```

Ya dentro del servidor:

```bash
mkdir -p ~/scanf-api && tar -xzf ~/scanf-api.tgz -C ~/scanf-api
cd ~/scanf-api
DOMAIN=scanf-api.duckdns.org EMAIL=tu@correo.com bash deploy/setup-server.sh
```

El script instala Node 20, MySQL, Nginx, PM2 y Certbot; **importa `database/scanf_database.sql`**; crea un usuario
`scanf_api` con permisos mínimos; genera contraseñas aleatorias en `.env`; arranca la API con PM2 y pide el
certificado HTTPS. Al final imprime la URL y el estado de salud.

## 5. Verificar

```bash
curl https://scanf-api.duckdns.org/api/v1/health
# {"status":"ok","db":"up","push":"disabled"}
```

- Documentación interactiva (Swagger): `https://scanf-api.duckdns.org/api/docs`
- Prueba completa de punta a punta (desde el servidor o desde tu PC):

```bash
cd ~/scanf-api
BASE_URL=https://scanf-api.duckdns.org/api/v1 npm run smoke
# Resultado esperado: "... correctas, 0 con fallos"
```

La prueba crea y borra sus propios datos, así que se puede repetir. Agrega `SMOKE_OFF=true` para probar
también la consulta a Open Food Facts.

## 6. Cambiar las contraseñas de prueba (obligatorio)

`admin@scanf.com` y `user@scanf.com` vienen con contraseñas públicas (`Admin123!`, `User123!`).

```bash
cd ~/scanf-api
node scripts/hash-password.js "UnaContraseñaSegura123"      # imprime un hash $2a$...
sudo mysql scanf_db -e "UPDATE users SET password_hash='PEGA_AQUI_EL_HASH' WHERE email='admin@scanf.com';"
```

Repite para el usuario. (Después de cambiarlas, la prueba de humo necesita
`ADMIN_PASSWORD=... USER_PASSWORD=... npm run smoke`.)

## 7. Notificaciones push (Firebase)

1. Firebase Console → tu proyecto → ⚙️ **Configuración del proyecto → Cuentas de servicio → Generar nueva clave privada**.
   Se descarga un `.json`. **Es un secreto: no va en la app ni en Git.**
2. Súbelo al servidor:
   ```powershell
   ssh -i C:\ruta\scanf-key.pem ubuntu@TU_ELASTIC_IP "mkdir -p ~/scanf-api/secrets"
   scp -i C:\ruta\scanf-key.pem C:\ruta\mi-proyecto-firebase-adminsdk.json ubuntu@TU_ELASTIC_IP:~/scanf-api/secrets/firebase-service-account.json
   ```
3. En el servidor:
   ```bash
   cd ~/scanf-api
   chmod 600 secrets/firebase-service-account.json
   sed -i 's|^GOOGLE_APPLICATION_CREDENTIALS=.*|GOOGLE_APPLICATION_CREDENTIALS=/home/ubuntu/scanf-api/secrets/firebase-service-account.json|' .env
   pm2 restart scanf-api --update-env
   curl https://scanf-api.duckdns.org/api/v1/health      # ahora debe decir "push":"enabled"
   ```

La API envía cada aviso como una **notificación del sistema Android** (aparece en la barra de notificaciones del teléfono,
también con la app cerrada). El mensaje lleva `notification` (título y texto) y `data` (type, refId, barcode, para abrir la
pantalla correcta al tocarla). Los tokens que FCM ya no reconoce se eliminan solos.

## 8. Conectar la app Android

1. En `app/build.gradle.kts` del proyecto de Android Studio:
   ```kotlin
   buildConfigField("String", "BASE_URL", "\"https://scanf-api.duckdns.org/api/v1/\"")
   ```
2. Coloca `google-services.json` (de la misma app de Firebase, paquete `com.cristo.scanf`) en `app/`.
3. Sincroniza Gradle y ejecuta la app. Inicia sesión con `admin@scanf.com` o `user@scanf.com`.

## 9. Operación diaria

| Tarea | Comando (en el servidor) |
|---|---|
| Ver logs | `pm2 logs scanf-api` |
| Reiniciar | `pm2 restart scanf-api` |
| Estado | `pm2 status` |
| Actualizar el código | sube un nuevo `.tgz`, descomprímelo sobre `~/scanf-api` (sin tocar `.env` ni `secrets/`) y `cd ~/scanf-api && npm ci --omit=dev && pm2 restart scanf-api` |
| Respaldo de la base | `sudo mysqldump scanf_db > respaldo-$(date +%F).sql` |
| Renovar el certificado | automático (Certbot instala un temporizador). Prueba: `sudo certbot renew --dry-run` |

> **Nunca vuelvas a importar `scanf_database.sql` en un servidor con datos:** empieza con `DROP DATABASE` y los borraría.
> El script `setup-server.sh` ya lo evita (si la base existe, no la importa).

## 10. Problemas frecuentes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `certbot` falla con "Timeout" o "unauthorized" | El dominio aún no apunta a la IP, o el puerto 80 está cerrado | Revisa `nslookup` y el grupo de seguridad; vuelve a correr el script |
| `curl .../health` da `502 Bad Gateway` | La API no está corriendo | `pm2 logs scanf-api` (casi siempre falta algo en `.env`) |
| `health` dice `"db":"down"` | Contraseña de MySQL distinta a la del `.env` | Vuelve a correr `setup-server.sh`: la reasigna según el `.env` |
| La app dice "Sin conexión" | URL base incorrecta o sin `/api/v1/` final | Revisa `BASE_URL` en `app/build.gradle.kts` |
| La app dice "Tu sesión expiró" al instante | Cambió el `JWT_SECRET` | No lo cambies una vez en uso (invalida todas las sesiones) |
| 429 "Demasiados intentos" | Límite de login (30 por 15 min por IP) | Espera unos minutos |
| `push: disabled` | Falta la cuenta de servicio | Paso 7 |

## Seguridad: resumen

- MySQL solo escucha en el propio servidor; el usuario de la API tiene `SELECT/INSERT/UPDATE/DELETE` únicamente sobre `scanf_db`.
- Contraseñas con **bcrypt**; sesiones con **JWT** de 24 h. El rol se revalida contra la base en cada petición,
  así que desactivar una cuenta o cambiar su rol surte efecto de inmediato.
- La autorización por rol se aplica **en el servidor** en cada endpoint (401 sin sesión, 403 sin permiso).
- Límite de intentos en login/registro y en el formulario público de Contáctame; cabeceras de seguridad con Helmet.
- Todo el tráfico externo va por HTTPS; el puerto 80 solo redirige.
- Para pruebas locales existe `DISABLE_RATE_LIMIT=true`: **nunca** lo actives en producción.

## Desarrollo local (opcional)

```bash
cp .env.example .env          # rellena DB_*, JWT_SECRET
npm install
mysql -u root -p --default-character-set=utf8mb4 < database/scanf_database.sql
npm run dev                   # http://localhost:3000/api/v1/health
npm test                      # pruebas unitarias
npm run smoke                 # prueba de punta a punta contra la API local
```

La app Android bloquea HTTP sin cifrar, por lo que el emulador (`http://10.0.2.2:3000`) no puede hablar con una API local
sin una excepción de red solo para depuración. Lo más simple es probar contra la API desplegada con HTTPS.
