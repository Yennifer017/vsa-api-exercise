# Enrollment API

API REST de una unidad académica ficticia para **registrar estudiantes, registrar cursos y asignar cursos a estudiantes**.

- **Java 17+ · Spring Boot 3.5 · Maven Wrapper**
- **Vertical Slice Architecture (VSA)** con endpoints en estilo **REPR** (Request-Endpoint-Response) y un **Command** como entrada de cada caso de uso.
- **PostgreSQL** (Docker Compose) con **JPA/Hibernate** y migraciones versionadas con **Flyway**.
- Asignación de cursos **transaccional**: descontar cupo y registrar la asignación ocurren juntos o no ocurren.
- **Spring Security + JWT**: cada operación exige un permiso (401 sin token válido, 403 sin el permiso).
- Validación con **Jakarta Bean Validation**, errores **uniformes** y contrato **OpenAPI** con respuestas de éxito y de error.

## Requisitos

| Herramienta | Versión |
|---|---|
| JDK | 17 o superior (verifique con `java -version`) |
| Docker + Docker Compose | Para la base de datos PostgreSQL, el backend en contenedor (y las pruebas con Testcontainers) |
| Conexión a Internet | Solo la primera vez, para que el wrapper descargue Maven y las dependencias |

**No necesita instalar Maven**: el proyecto incluye Maven Wrapper (`mvnw` / `mvnw.cmd`).

## Imagen publicada

| | |
|---|---|
| Imagen | [`yennifer017/enrollment-api`](https://hub.docker.com/r/yennifer017/enrollment-api) (Docker Hub) |
| Etiqueta | `1.0.0` (la misma versión del `pom.xml`) |
| Contenido | Build multi-stage ([`Dockerfile`](Dockerfile)): JRE 17 y el jar, usuario no root `app` |

```bash
docker pull yennifer017/enrollment-api:1.0.0
```

Los pasos para construirla y publicarla están en [docs/GUIA_PUBLICACION.md](docs/GUIA_PUBLICACION.md).

## Docker Compose (base de datos y backend)

Las credenciales viven en un archivo `.env` que **no se versiona** (está en `.gitignore`). Créelo desde la plantilla y cambie **todos** los valores `cambia-esto...` (los de seguridad se explican en [Seguridad (Fase 4)](#seguridad-fase-4)):

```bash
cp .env.example .env             # Windows: copy .env.example .env
docker compose up -d             # PostgreSQL 16 (volumen "pgdata") y backend desde la imagen publicada
docker compose ps                # espere a que ambos estén "healthy"
curl http://localhost:8080/actuator/health   # {"status":"UP"}
docker compose logs -f backend   # registro del backend, en JSON
```

La API queda en `http://localhost:8080` (cambie `APP_PORT` en `.env` si ese puerto está ocupado). El backend espera a que PostgreSQL esté listo y se conecta por la red interna de Compose a `postgres:5432`; no usa `DB_HOST` ni `DB_PORT` del `.env`, que son para conectarse desde el equipo.

Compose **no compila**: usa la imagen publicada. Para probar cambios del código en contenedores, construya la imagen con `docker build -t yennifer017/enrollment-api:1.0.0 .` y repita `docker compose up -d`; Compose usa la imagen local si existe.

Para levantar **solo la base de datos** y ejecutar el backend con Maven: `docker compose up -d postgres`.

La aplicación lee el mismo `.env` (`spring.config.import: optional:file:.env[.properties]`); las variables de entorno del sistema tienen prioridad. Al arrancar, **Flyway** aplica las migraciones de `src/main/resources/db/migration/` y Hibernate solo valida el esquema (`ddl-auto: validate`).

| Variable | Uso | Ejemplo |
|---|---|---|
| `DB_HOST` | Host de PostgreSQL | `localhost` |
| `DB_PORT` | Puerto publicado en el equipo | `5433` |
| `DB_NAME` | Base de datos | `enrollment` |
| `DB_USERNAME` | Usuario | `enrollment` |
| `DB_PASSWORD` | Contraseña | (la suya) |
| `APP_PORT` | Puerto del equipo para el backend en Docker | `8080` |
| `SPRING_PROFILES_ACTIVE` | Formato del log en Docker: `json`, o vacío para texto plano | `json` |

> **¿Por qué 5433 y no 5432?** Si en el equipo hay un PostgreSQL instalado de forma nativa (por ejemplo, el servicio `postgresql-x64-NN` en Windows), este ya ocupa el puerto 5432. Docker publica el mismo puerto sin error, pero las conexiones a `localhost:5432` llegan al PostgreSQL local, y la aplicación falla al arrancar (`password authentication failed for user "enrollment"` o `database "enrollment" does not exist`). Por eso la plantilla publica el contenedor en el 5433. Si su puerto 5432 está libre, puede usarlo cambiando `DB_PORT` en `.env`. Para ver qué proceso ocupa un puerto: `netstat -ano | findstr :5432` (Windows) o `lsof -i :5432` (Linux/macOS).

Para borrar los datos y empezar de cero: `docker compose down -v`.

## Compilar y arrancar (un solo comando)

Linux / macOS / Git Bash:

```bash
./mvnw spring-boot:run
```

Windows (CMD o PowerShell):

```bat
mvnw.cmd spring-boot:run
```

La API queda disponible en `http://localhost:8080`.

| Recurso | URL |
|---|---|
| API | `http://localhost:8080/api/...` |
| Swagger UI (probar endpoints) | `http://localhost:8080/swagger-ui.html` |
| Contrato OpenAPI | `http://localhost:8080/openapi.yaml` (fuente: [`docs/openapi.yaml`](docs/openapi.yaml)) |

Otros comandos útiles:

```bash
./mvnw test                      # pruebas unitarias y de integración (ver "Pruebas")
./mvnw package                   # genera target/enrollment-api-1.0.0.jar
java -jar target/enrollment-api-1.0.0.jar
```

> Si `./mvnw` no tiene permiso de ejecución al descomprimir el .zip: `chmod +x mvnw`.

## Diagnóstico: health check y log JSON

### Health check

`GET /actuator/health` es público y solo informa el estado global, incluida la conexión a la base de datos:

| Situación | HTTP | Cuerpo |
|---|---|---|
| Todo funciona | 200 | `{"status":"UP"}` |
| Sin base de datos (responde en unos 3 s) | 503 | `{"status":"DOWN"}` |

Es el único endpoint de Actuator habilitado: los demás responden 401 sin token y 404 con token.

### Log JSON

El perfil `json` escribe una línea JSON por evento. Compose lo activa por defecto; sin el perfil, el log es texto plano. Para activarlo con Maven:

```bash
SPRING_PROFILES_ACTIVE=json ./mvnw spring-boot:run               # Linux / macOS / Git Bash
```

```powershell
$env:SPRING_PROFILES_ACTIVE="json"; .\mvnw.cmd spring-boot:run   # PowerShell
```

Cada petición deja una línea con su resultado (formateada aquí para leerla):

```json
{
  "@timestamp": "2026-12-28T00:36:43.963008296Z",
  "message": "POST /api/courses -> 201 (1316 ms)",
  "logger_name": "com.academia.enrollment.shared.web.CorrelationIdFilter",
  "level": "INFO",
  "correlationId": "demo-curso",
  "method": "POST", "path": "/api/courses", "status": 201, "durationMs": 1316
}
```

- **Correlación:** `correlationId` está en todas las líneas de una petición y se devuelve en el encabezado `X-Correlation-Id`. El cliente puede enviar el suyo; si no, se genera un UUID. Para ver una sola petición: `docker compose logs --no-log-prefix backend | grep <id>` (PowerShell: `| Select-String <id>`).
- **Sin datos sensibles:** no se registran cuerpos, encabezados (contraseñas, tokens) ni parámetros de consulta, y los errores de PostgreSQL no incluyen los valores de la fila.
- Las consultas correctas a `/actuator/health` no se registran, para no llenar el log.

Las respuestas y líneas reales están en [docs/EVIDENCIA_FASE5.md](docs/EVIDENCIA_FASE5.md).

## Seguridad (Fase 4)

Cada solicitud se autentica con un **JWT Bearer** firmado con HS256 y emitido por la propia API. Cada operación exige un **permiso**, no un rol. Sin token válido la respuesta es 401; con token válido pero sin el permiso, 403. Ambas usan el mismo formato que el resto de errores ([docs/API.md](docs/API.md#formato-de-error)).

### Variables de entorno

| Variable | Obligatoria | Descripción |
|---|---|---|
| `JWT_SECRET` | sí | Clave de firma, mínimo 32 bytes. Genérela con `openssl rand -base64 48` |
| `JWT_ISSUER` | no (`enrollment-api`) | Emisor que se escribe en el token y se exige al validarlo |
| `JWT_EXPIRATION_SECONDS` | no (`1800`) | Duración del token, entre 1 y 3600 segundos |
| `APP_ADMIN_PASSWORD` | sí | Contraseña del usuario `admin` (máx. 72 bytes) |
| `APP_USER_PASSWORD` | sí | Contraseña del usuario `asistente` (máx. 72 bytes) |

La aplicación **no arranca** si falta una variable obligatoria, si la clave es corta o si conserva el valor `cambia-esto...` de la plantilla. El mensaje indica qué variable corregir, sin mostrar su valor.

### Arrancar con las variables

Si existe un `.env` en la carpeta desde la que arranca, la aplicación lo lee sola: basta con `./mvnw spring-boot:run`. Para exportar las variables a la sesión:

Linux / macOS / Git Bash:

```bash
set -a; source .env; set +a
./mvnw spring-boot:run
```

Windows (PowerShell):

```powershell
Get-Content .env -Encoding UTF8 | Where-Object { $_ -match '^\s*[^#\s][^=]*=' } | ForEach-Object {
  $name, $value = $_ -split '=', 2
  Set-Item -Path "Env:$($name.Trim())" -Value $value.Trim()
}
.\mvnw.cmd spring-boot:run
```

### Usuarios y permisos

| Permiso | Operación | `admin` (ADMIN) | `asistente` (ASSISTANT) |
|---|---|---|---|
| `students:write` | `POST /api/students` | sí | sí |
| `courses:write` | `POST /api/courses` | sí | **no** |
| `courses:read` | `GET /api/courses/{code}/students` | sí | sí |
| `enrollments:write` | `POST /api/students/{id}/courses` | sí | sí |
| `enrollments:read` | `GET /api/students/{id}/courses` | sí | sí |

Son públicos solo `POST /api/auth/login`, `GET /actuator/health` y la documentación (`/openapi.yaml`, `/swagger-ui.html`, `/swagger-ui/**`, `/v3/api-docs/**`).

### Obtener un token

```bash
curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d "{\"usuario\":\"admin\",\"contrasena\":\"$APP_ADMIN_PASSWORD\"}"
# {"token":"eyJ...","tipo":"Bearer","expiraEnSegundos":1800}

TOKEN=eyJ...   # pegue aquí el valor de "token"
```

Con el cliente HTTP de IntelliJ IDEA, [`requests.http`](requests.http) inicia sesión, guarda los tokens y ejecuta los tres escenarios (acceso válido, 401 y 403). En Swagger UI, pegue el token en **Authorize**.

Las respuestas reales están en [docs/EVIDENCIA_FASE4.md](docs/EVIDENCIA_FASE4.md).

## Prueba rápida con curl

Todas las operaciones necesitan un token. Guárdelo en `TOKEN` (ver [Obtener un token](#obtener-un-token)).

```bash
# 1. Registrar estudiante  -> 201
curl -s -X POST localhost:8080/api/students -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"carne":"2026-0001","nombre":"Ana","apellido":"López","correo":"ana@universidad.edu"}'

# 2. Registrar curso (cupo 1)  -> 201
curl -s -X POST localhost:8080/api/courses -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"codigo":"MAT101","nombre":"Matemática I","descripcion":"Álgebra","cupo":1}'

# 3. Asignar curso 1 al estudiante 1  -> 201
curl -s -X POST localhost:8080/api/students/1/courses -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"cursoId":1}'

# 4. Repetir la asignación  -> 409 COURSE_ALREADY_ASSIGNED
curl -s -X POST localhost:8080/api/students/1/courses -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"cursoId":1}'

# 5. Cursos del estudiante  -> 200
curl -s localhost:8080/api/students/1/courses -H "Authorization: Bearer $TOKEN"

# 6. Entrada inválida (cupo 0)  -> 400 VALIDATION_ERROR
curl -s -X POST localhost:8080/api/courses -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"codigo":"X1","nombre":"X","cupo":0}'

# 7. Estudiantes del curso MAT101 asignados en un rango de fechas (inclusive, UTC)  -> 200
curl -s 'localhost:8080/api/courses/MAT101/students?from=2026-01-01&to=2026-12-31' \
  -H "Authorization: Bearer $TOKEN"
```

En Windows PowerShell use `curl.exe` (no el alias `curl`) o, más simple, Swagger UI.

## Estructura

```
enrollment-api/
├── mvnw, mvnw.cmd, .mvn/            Maven Wrapper
├── pom.xml
├── Dockerfile, .dockerignore        Imagen del backend (JRE 17, usuario sin privilegios)
├── docker-compose.yml               PostgreSQL 16 + volumen persistente y backend (imagen publicada)
├── .env.example                     Plantilla de credenciales (.env no se versiona)
├── requests.http                    Acceso válido, 401 y 403 (cliente HTTP de IntelliJ)
├── docs/
│   ├── openapi.yaml                 Contrato OpenAPI (éxito y error)
│   ├── ARCHITECTURE.md              VSA, REPR y reglas de dependencia
│   ├── DATA_MODEL.md                Entidades, campos y restricciones
│   ├── API.md                       Endpoints, reglas, errores y ejemplos
│   ├── EVIDENCIA_FASE4.md           Respuestas observadas: acceso válido, 401 y 403
│   ├── EVIDENCIA_FASE5.md           Health check y log JSON observados
│   ├── GUIA_PUBLICACION.md          Cómo publicar la imagen en Docker Hub
│   └── DECISIONS.md                 Decisiones, supuestos y campos agregados
└── src/
    ├── main/java/com/academia/enrollment/
    │   ├── EnrollmentApplication.java
    │   ├── config/                  Beans de configuración (Clock)
    │   ├── shared/                  Núcleo compartido: dominio, puertos, persistencia JPA, errores, seguridad
    │   └── features/                Un paquete por slice (caso de uso)
    │       ├── auth/login/             <- emite el JWT
    │       ├── students/registerstudent/
    │       ├── courses/registercourse/
    │       ├── courses/listcoursestudents/ <- GET por rango de fechas (consulta propia del slice)
    │       └── enrollments/
    │           ├── assigncourse/           <- slice REPR con Command, transaccional
    │           └── liststudentcourses/
    ├── main/resources/db/
    │   ├── migration/V1__init_schema.sql   Tablas y restricciones (UNIQUE, CHECK, FK)
    │   └── vendor/{postgresql,h2}/V2__...  Unicidad sin distinguir mayúsculas, por motor
    └── test/java/...                Pruebas unitarias (casos de uso) e integración (HTTP + BD)
```

Cada slice contiene todo lo suyo: `Request`, `Endpoint`, `Response`, `Command`/`Query` y `Handler` (caso de uso). Detalles en [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Documentación

- [Arquitectura](docs/ARCHITECTURE.md)
- [Modelo de datos](docs/DATA_MODEL.md)
- [API: endpoints, reglas y errores](docs/API.md)
- [Decisiones, supuestos y campos agregados](docs/DECISIONS.md)
- [Evidencia de la Fase 4](docs/EVIDENCIA_FASE4.md)
- [Evidencia de la Fase 5](docs/EVIDENCIA_FASE5.md)
- [Guía de publicación de la imagen](docs/GUIA_PUBLICACION.md)
- [Contrato OpenAPI](docs/openapi.yaml)

## Pruebas

```bash
./mvnw test
```

| Suite | Base de datos | Requiere |
|---|---|---|
| `AssignCourseHandlerTest`, `RegistrationHandlersTest` | Dobles en memoria (sin Spring) | Nada |
| `SecurityPropertiesTest`, `GlobalExceptionHandlerSecurityTest` | Ninguna | Nada |
| `SecurityIntegrationTest` (login, 401, 403, rutas públicas) | H2 en modo PostgreSQL | Nada |
| `ObservabilityIntegrationTest` (health check, log JSON, correlación) | H2 en modo PostgreSQL | Nada |
| `PostgresEnrollmentApiIntegrationTest` | PostgreSQL 16 real con **Testcontainers** | Docker en ejecución; si no hay Docker la clase se **omite** |
| `H2EnrollmentApiIntegrationTest` | H2 en modo PostgreSQL (perfil `h2`) | Nada |

Las pruebas usan credenciales ficticias de `src/test/resources/config/application.yml`; no necesitan `.env`.

Las suites `Postgres...` y `H2...` ejecutan **las mismas pruebas** (`AbstractEnrollmentApiIntegrationTest`) y las mismas migraciones Flyway: flujo HTTP completo, rollback de la transacción de asignación, concurrencia sobre el último lugar, restricciones `UNIQUE`/`CHECK`, consulta por rango de fechas e intento de inyección SQL. La referencia es la de PostgreSQL; la de H2 permite verificar todo en equipos sin Docker.
