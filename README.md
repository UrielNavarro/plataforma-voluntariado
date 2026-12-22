# Plataforma de Voluntariado

Sistema compuesto por una API REST en Spring Boot conectada a MongoDB Atlas, una consola web básica para administración/pruebas y una aplicación móvil nativa en Android (Kotlin) para consultar convocatorias y gestionar inscripciones.

El proyecto nació como práctica universitaria de bases de datos en la nube y posteriormente se refactorizó para incorporar autenticación stateless con JWT, control de acceso por roles (`VOLUNTARIO` / `ADMIN`), contraseñas hasheadas con BCrypt e inscripciones únicas con actualización atómica de cupo.

## Estructura del repositorio

```text
plataforma-voluntariado/
├── api-voluntariado/   # Backend Java / Spring Boot + consola web en src/main/resources/static/
├── android-app/        # Cliente móvil Android (Kotlin, XML + ViewBinding, Retrofit)
└── docs/
    ├── screenshots/
    └── sample-convocatorias.json
```

## Stack tecnológico

- **Backend:** Java 21, Spring Boot 4.x, Spring Security, Spring Data MongoDB, JJWT 0.12.6, BCrypt, Jakarta Validation, Maven.
- **Base de datos:** MongoDB Atlas (colecciones `usuarios`, `convocatorias`, `inscripciones` con índices automáticos).
- **Web:** HTML, Bootstrap 5.3 y JavaScript (`fetch`) servidos desde `static/` en el mismo puerto de la API.
- **Móvil:** Kotlin, Android Studio, ViewBinding, Retrofit 2.11 + Gson, OkHttp Interceptor y `SharedPreferences` para sesión.

## Capturas

<!-- Sube tus capturas en docs/screenshots/ y descomenta este bloque -->
<!--
| Login | Listado | Detalle e inscripción | Consola web (ADMIN) |
| :---: | :---: | :---: | :---: |
| ![Login](docs/screenshots/login.png) | ![Listado](docs/screenshots/listado.png) | ![Detalle](docs/screenshots/detalle.png) | ![Web](docs/screenshots/web-admin.png) |
-->

## Modelo de datos (MongoDB)

No hace falta crear la base de datos ni las colecciones manualmente: MongoDB las genera al primer insert y Spring Data crea los índices al iniciar (`spring.data.mongodb.auto-index-creation=true`).

- `usuarios`: índice único en `correo`. Los registros públicos nacen siempre con `rol: "VOLUNTARIO"` y contraseña cifrada con BCrypt (el campo `password` está marcado como `WRITE_ONLY` y no se serializa en respuestas).
- `convocatorias`: índices en `categoria` y `estado`. El contador `voluntarios_registrados` solo lo modifica el servidor.
- `inscripciones`: índice único compuesto `(convocatoria_id, usuario_id)` para impedir duplicados incluso ante peticiones simultáneas.

## Endpoints principales

| Método | Ruta | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/usuarios/registro` | Público | Registra un `VOLUNTARIO` y devuelve JWT + usuario |
| `POST` | `/api/usuarios/login` | Público | Valida credenciales y devuelve JWT (vigencia 24 h) |
| `GET` | `/api/convocatorias` | Público | Lista todas las convocatorias |
| `GET` | `/api/convocatorias/{id}` | Público | Obtiene el detalle por ID |
| `GET` | `/api/convocatorias/categoria/{categoria}` | Público | Filtra por categoría (sin distinción de mayúsculas) |
| `GET` | `/api/convocatorias/{id}/inscripcion` | Autenticado | Indica si el usuario actual está inscrito |
| `POST` | `/api/convocatorias/{id}/inscripcion` | Autenticado | Registra inscripción e incrementa cupo atómicamente |
| `DELETE` | `/api/convocatorias/{id}/inscripcion` | Autenticado | Cancela inscripción y reabre el estado si había cupo lleno |
| `POST` | `/api/convocatorias` | `ADMIN` | Crea una convocatoria |
| `PUT` | `/api/convocatorias/{id}` | `ADMIN` | Actualiza convocatoria (valida no bajar cupo bajo inscritos) |
| `DELETE` | `/api/convocatorias/{id}` | `ADMIN` | Elimina convocatoria y sus inscripciones |

Las rutas protegidas esperan el header `Authorization: Bearer <token>`.

## Cómo ejecutarlo localmente

### Requisitos

- JDK 21 y Maven (o usar el wrapper `mvnw`).
- Clúster gratuito en MongoDB Atlas (o instancia local de MongoDB).
- Android Studio (opcional, solo para compilar la app móvil).

### 1. Backend y consola web (`api-voluntariado/`)

1. Genera una clave `JWT_SECRET` de al menos 32 caracteres. En PowerShell:
   ```powershell
   $bytes = New-Object byte[] 48
   [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
   [Convert]::ToBase64String($bytes)
   ```
2. Configura las variables de entorno (en tu terminal o en *Run > Edit Configurations* de IntelliJ):
   ```powershell
   $env:MONGODB_URI="mongodb+srv://<usuario>:<password>@<cluster>.mongodb.net/?retryWrites=true&w=majority"
   $env:JWT_SECRET="<clave_generada>"
   ```
3. Arranca el servidor:
   ```powershell
   cd api-voluntariado
   .\mvnw.cmd spring-boot:run
   ```
4. Abre `http://localhost:8080/` para usar la consola web.

**Datos de prueba y cuenta ADMIN:**
- Puedes importar `docs/sample-convocatorias.json` directamente en la colección `convocatorias` desde MongoDB Compass o Atlas.
- El registro público no permite elegir rol por seguridad. Para crear un `ADMIN`, registra una cuenta normal, cambia su campo `rol` a `"ADMIN"` en MongoDB y vuelve a iniciar sesión para obtener un JWT nuevo con ese rol.

### 2. Aplicación Android (`android-app/`)

1. Abre la carpeta `android-app/` en Android Studio y sincroniza Gradle.
2. Según dónde ejecutes la app:
   - **Dispositivo físico por USB (configuración por defecto):** usa `http://localhost:8080/` y activa el reenvío de puerto con el servidor corriendo:
     ```powershell
     adb reverse tcp:8080 tcp:8080
     ```
     Si `adb` no está en tu `PATH` en Windows:
     ```powershell
     & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8080 tcp:8080
     ```
   - **Emulador de Android Studio:** agrega esta línea en `android-app/local.properties` antes de compilar:
     ```properties
     API_BASE_URL=[http://10.0.2.2:8080/](http://10.0.2.2:8080/)
     ```
3. Ejecuta la aplicación desde Android Studio (**Run**).

## Limitaciones actuales y mejoras pendientes

- No está desplegado en un hosting público; la app móvil se conecta a una instancia local del backend.
- El token JWT se almacena en `SharedPreferences` estándar (`MODE_PRIVATE`); en producción convendría migrarlo a almacenamiento cifrado / Keystore y agregar refresh tokens.
- La interfaz móvil usa vistas XML sencillas y filtro solo por categoría; quedan pendientes filtros combinados (ciudad, fecha, estado) y pruebas automatizadas de integración.