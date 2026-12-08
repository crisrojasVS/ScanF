# ScanF

**Escanea, conoce y elige mejor.** App Android que lee el código de barras de un producto y muestra
su Nutri-Score, calorías, nivel de procesamiento (NOVA) e ingredientes, con datos de
[Open Food Facts](https://world.openfoodfacts.org) servidos por una API REST propia.

Proyecto integrador · Unidad 4 · Desarrollo de aplicaciones móviles (Android nativo).

| | |
|---|---|
| **Integrantes** | _(agrega aquí los nombres de la pareja)_ |
| **API (HTTPS)** | `https://scanf.52-72-205-25.nip.io/api/v1/`  |
| **Plataforma** | Android 8.0+ (minSdk 26) · Kotlin · Jetpack Compose |

---

## ¿Qué hace?

Tres procesos de negocio entre dos roles:

| Proceso | Usuario | Administrador |
|---|---|---|
| **1. Escaneo y consulta** | Escanea con la cámara (con linterna) o escribe el código; ve la ficha del producto; historial, búsqueda y favoritos (con caché sin conexión) | Gestiona el catálogo de productos (crear, editar, eliminar) |
| **2. Listas de compras** | Crea listas, agrega productos escaneándolos, marca lo comprado y ve el Nutri-Score de cada artículo | — |
| **3. Moderación de datos** | Reporta un dato incorrecto y recibe una notificación push cuando se revisa | Resuelve o rechaza reportes (puede corregir los valores del producto), atiende mensajes de Contáctame, gestiona usuarios y envía alertas push |

Pantallas obligatorias: **Login**, **Registro** y **Contáctame** (envía el formulario a la API y
abre correo, teléfono o WhatsApp con Intents).

### Roles
- **Usuario** (`user`): escáner, historial, favoritos, listas, reportes, perfil y notificaciones.
- **Administrador** (`admin`): panel con estadísticas, reportes, usuarios, productos, mensajes y alertas.
  El rol viaja en el JWT; la **API valida el rol en cada endpoint** (401 sin token, 403 sin permiso) y
  la app lleva a cada rol a destinos distintos.

### Hardware (4 tipos, cada uno al servicio de un proceso)
| Hardware | Uso | Dónde está |
|---|---|---|
| **Cámara** (CameraX + ML Kit) | Lee el código de barras | `features/scanner/data/datasource/CameraScannerDataSource` |
| **Flash (linterna)** | Escanear con poca luz | mismo data source, expuesto por `TorchRepository` |
| **Micrófono** (SpeechRecognizer) | Dicta artículos a una lista ("leche, pan y huevos") | `features/voice` (`SpeechRecognizerDataSource`, `SpokenItemsParser`) |
| **Huella / rostro** (BiometricPrompt) | Bloquea la app (siempre al admin, opcional al usuario desde *Perfil*) y confirma cambiar contraseña / eliminar usuarios | `features/security` (`BiometricDataSource`, `AppLockImpl`) |

Cada uno está detrás de una interfaz de dominio, se usa desde casos de uso, pide el permiso en tiempo de
ejecución cuando hace falta (con manejo de rechazo y de rechazo permanente → enlace a Ajustes) y se libera al salir de la pantalla.
Si el teléfono no tiene huella/PIN registrado, la app no se bloquea (nadie queda fuera de su cuenta).

### Notificaciones push (Firebase Cloud Messaging)
- El dispositivo se **registra en la API al iniciar sesión** (`POST /devices`) y se **desasocia al cerrar sesión**.
- El **backend** envía el push con Firebase Admin SDK ante eventos reales: el admin resuelve un reporte, cambia la información nutricional de un producto que tienes en favoritos, responde tu mensaje de Contáctame o envía una alerta; y los administradores reciben un aviso cuando llega un reporte o un mensaje nuevo.
- Canal propio `scanf_alerts`; el permiso `POST_NOTIFICATIONS` (Android 13+) se pide en contexto, nunca al abrir la app.
- Al tocar la notificación se abre la pantalla correspondiente (Mis reportes o la ficha del producto).
- La cuenta de servicio de Firebase **solo vive en el servidor**, nunca en la app ni en este repositorio.

---

## Arquitectura

**MVVM + Clean Architecture**, organizada por funcionalidad. Cada feature tiene sus capas:

```
app/src/main/java/com/cristo/scanf/
├── core/                      # Piezas compartidas
│   ├── common/                # AppResult / AppError, validadores
│   ├── database/              # Room (caché del historial)
│   ├── di/                    # Módulos Hilt: red, base de datos, sesión
│   ├── navigation/            # NavHost, rutas, barras inferiores, deep links
│   ├── network/               # Interceptores (Bearer, 401), safeApiCall
│   ├── notifications/         # Canal y notificaciones
│   ├── permissions/           # Permisos en tiempo de ejecución
│   ├── session/               # Sesión (DataStore) detrás de una abstracción
│   └── ui/components/         # Componentes Compose reutilizables
├── features/
│   ├── auth/  contact/  product/  scanner/  history/  favorites/
│   ├── lists/  reports/  notifications/  profile/  home/  admin/
│   └── <feature>/
│       ├── data/              # API (Retrofit), DTOs, mappers, repositorios (impl.), data sources
│       ├── domain/            # Modelos, interfaces de repositorio, casos de uso
│       ├── presentation/      # ViewModel + pantallas Compose
│       └── di/                # Módulos Hilt de la feature
└── ui/theme/                  # Tema Material 3
```

Reglas que se respetan:
- Los **composables no tienen lógica**: observan un `StateFlow` inmutable con `collectAsStateWithLifecycle()`; el `MutableStateFlow` es privado en el ViewModel.
- Los **ViewModel consumen solo casos de uso**. Las interfaces de repositorio viven en `domain/` y sus implementaciones en `data/`.
- Los **DTOs `@Serializable` no salen de `data/`**: se convierten con mappers a modelos de dominio.
- Los errores de red se convierten en `AppResult.Failure(AppError)` para que la UI siempre muestre un mensaje (carga, vacío y error con reintento).
- **Hilt** provee todas las dependencias desde módulos en `di/`.

### Tecnologías
Kotlin · Jetpack Compose + Material 3 · Navigation Compose · ViewModel + StateFlow · Corrutinas ·
Hilt · Retrofit 3 + kotlinx.serialization + OkHttp (interceptor `Authorization: Bearer`) ·
Room (caché sin conexión) · DataStore (sesión) · CameraX + ML Kit · Firebase Cloud Messaging ·
Coil · Version Catalog (`gradle/libs.versions.toml`).

### Sesión y seguridad en la app
- Token y rol se guardan con DataStore detrás de la interfaz `SessionStorage`.
- Un **interceptor de OkHttp** agrega `Authorization: Bearer <token>` a cada petición.
- Un **401** con token limpia la sesión y regresa al Login; el cierre de sesión borra también la caché de Room y no permite volver con *Atrás*.
- La sesión persiste al reabrir la app.

---

## Cómo ejecutar el proyecto

### Requisitos
- Android Studio (versión reciente con soporte para AGP 9) y **JDK 21**.
- SDK de Android 37 (compileSdk) instalado desde el SDK Manager.
- Un emulador o dispositivo con Android 8.0 o superior (para el escáner conviene un dispositivo real).

### Pasos
1. Clona el repositorio y ábrelo en Android Studio.
2. **URL de la API:** en `app/build.gradle.kts` cambia el valor de `BASE_URL` por la URL HTTPS de tu API:
   ```kotlin
   buildConfigField("String", "BASE_URL", "\"https://scanf.52-72-205-25.nip.io/api/v1/\"")
   ```
3. _(Opcional, para notificaciones push)_ Crea un proyecto en [Firebase](https://console.firebase.google.com),
   registra la app Android con el paquete `com.cristo.scanf`, descarga **`google-services.json`** y colócalo en `app/`.
   Sin ese archivo la app compila y funciona; solo no recibe push. El archivo está en `.gitignore`: cada integrante usa el suyo.
4. Sincroniza Gradle (*Sync Project with Gradle Files*) y ejecuta la configuración **app**.

Desde la terminal:
```powershell
.\gradlew.bat :app:assembleDebug
```

### Usuarios de prueba
Vienen en el script de la base de datos (`scanf_database.sql`):

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@scanf.com` | `Admin123!` |
| Usuario | `user@scanf.com` | `User123!` |

> Cámbialas antes de usar la API en producción.

### Pruebas unitarias
```powershell
.\gradlew.bat :app:testDebugUnitTest
```
54 pruebas con fakes (sin red ni emulador): casos de uso de autenticación, escaneo, listas, reportes y
alertas; ViewModels de Login, Registro y Listas; validadores, mapeo de errores HTTP (`safeApiCall`) y formato de fechas.
Los fakes están en `app/src/test/java/com/cristo/scanf/testutil/`.

---

## API y base de datos

- **API REST propia** (Node.js + Express) en la carpeta [`backend/`](backend/), con **JWT**, autorización por rol y
  JSON consistente, desplegada detrás de **HTTPS** (Nginx + Let's Encrypt) en **AWS EC2**, junto con su base de datos **MySQL**.
  Guía de despliegue paso a paso: [`backend/DEPLOY.md`](backend/DEPLOY.md). Prueba de punta a punta: `npm run smoke` (96 comprobaciones).
- **Base de datos:** `scanf_database.sql` (10 tablas: usuarios, productos, escaneos, favoritos, reportes,
  dispositivos, notificaciones, mensajes de contacto y listas de compras, con datos de ejemplo).
- **Endpoints:** `ScanF_API_Endpoints.docx` documenta los 54 endpoints, los códigos HTTP, el formato de error,
  los roles y el mensaje push. La API publica además su documentación interactiva (Swagger/OpenAPI) en `/api/docs`.

Endpoints mínimos que consume la app: `auth` (register, login, logout), `users/me`, `contact`, `devices`,
y el CRUD de cada proceso: `products`, `scans`, `favorites`, `lists`, `reports`, `notifications` y `admin/*`.

---

## Control de versiones
Historial de commits por etapas del proyecto: librerías base, red y sesión, login y registro, escaneo y
hardware, historial y favoritos, listas, notificaciones y perfil, módulo de administración, pruebas y documentación.
