# Enrollment API

API REST de una unidad académica ficticia para **registrar estudiantes, registrar cursos y asignar cursos a estudiantes**.

- **Java 17+ · Spring Boot 3.5 · Maven Wrapper**
- **Vertical Slice Architecture (VSA)** con endpoints en estilo **REPR** (Request-Endpoint-Response) y un **Command** como entrada de cada caso de uso.
- **PostgreSQL** (Docker Compose) con **JPA/Hibernate** y migraciones versionadas con **Flyway**.
- Asignación de cursos **transaccional**: descontar cupo y registrar la asignación ocurren juntos o no ocurren.
- Validación con **Jakarta Bean Validation**, errores **uniformes** y contrato **OpenAPI** con respuestas de éxito y de error.

## Requisitos

| Herramienta | Versión |
|---|---|
| JDK | 17 o superior (verifique con `java -version`) |
| Docker + Docker Compose | Para la base de datos PostgreSQL (y las pruebas con Testcontainers) |
| Conexión a Internet | Solo la primera vez, para que el wrapper descargue Maven y las dependencias |

**No necesita instalar Maven**: el proyecto incluye Maven Wrapper (`mvnw` / `mvnw.cmd`).

## Base de datos (Docker Compose)

Las credenciales viven en un archivo `.env` que **no se versiona** (está en `.gitignore`). Créelo desde la plantilla y cambie la contraseña:

```bash
cp .env.example .env        # Windows: copy .env.example .env
docker compose up -d        # PostgreSQL 16 con volumen persistente "pgdata"
docker compose ps           # espere a que el estado sea "healthy"
```

La aplicación lee el mismo `.env` (`spring.config.import: optional:file:.env[.properties]`); las variables de entorno del sistema tienen prioridad. Al arrancar, **Flyway** aplica las migraciones de `src/main/resources/db/migration/` y Hibernate solo valida el esquema (`ddl-auto: validate`).

| Variable | Uso | Ejemplo |
|---|---|---|
| `DB_HOST` | Host de PostgreSQL | `localhost` |
| `DB_PORT` | Puerto publicado en el equipo | `5433` |
| `DB_NAME` | Base de datos | `enrollment` |
| `DB_USERNAME` | Usuario | `enrollment` |
| `DB_PASSWORD` | Contraseña | (la suya) |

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

## Prueba rápida con curl

```bash
# 1. Registrar estudiante  -> 201
curl -s -X POST localhost:8080/api/students -H 'Content-Type: application/json' \
  -d '{"carne":"2026-0001","nombre":"Ana","apellido":"López","correo":"ana@universidad.edu"}'

# 2. Registrar curso (cupo 1)  -> 201
curl -s -X POST localhost:8080/api/courses -H 'Content-Type: application/json' \
  -d '{"codigo":"MAT101","nombre":"Matemática I","descripcion":"Álgebra","cupo":1}'

# 3. Asignar curso 1 al estudiante 1  -> 201
curl -s -X POST localhost:8080/api/students/1/courses -H 'Content-Type: application/json' \
  -d '{"cursoId":1}'

# 4. Repetir la asignación  -> 409 COURSE_ALREADY_ASSIGNED
curl -s -X POST localhost:8080/api/students/1/courses -H 'Content-Type: application/json' \
  -d '{"cursoId":1}'

# 5. Cursos del estudiante  -> 200
curl -s localhost:8080/api/students/1/courses

# 6. Entrada inválida (cupo 0)  -> 400 VALIDATION_ERROR
curl -s -X POST localhost:8080/api/courses -H 'Content-Type: application/json' \
  -d '{"codigo":"X1","nombre":"X","cupo":0}'

# 7. Estudiantes del curso MAT101 asignados en un rango de fechas (inclusive, UTC)  -> 200
curl -s 'localhost:8080/api/courses/MAT101/students?from=2026-01-01&to=2026-12-31'
```

En Windows PowerShell use `curl.exe` (no el alias `curl`) o, más simple, Swagger UI.

## Estructura

```
enrollment-api/
├── mvnw, mvnw.cmd, .mvn/            Maven Wrapper
├── pom.xml
├── docker-compose.yml               PostgreSQL 16 + volumen persistente
├── .env.example                     Plantilla de credenciales (.env no se versiona)
├── docs/
│   ├── openapi.yaml                 Contrato OpenAPI (éxito y error)
│   ├── ARCHITECTURE.md              VSA, REPR y reglas de dependencia
│   ├── DATA_MODEL.md                Entidades, campos y restricciones
│   ├── API.md                       Endpoints, reglas, errores y ejemplos
│   └── DECISIONS.md                 Decisiones, supuestos y campos agregados
└── src/
    ├── main/java/com/academia/enrollment/
    │   ├── EnrollmentApplication.java
    │   ├── config/                  Beans de configuración (Clock)
    │   ├── shared/                  Núcleo compartido: dominio, puertos, persistencia JPA, errores
    │   └── features/                Un paquete por slice (caso de uso)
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
- [Contrato OpenAPI](docs/openapi.yaml)

## Pruebas

```bash
./mvnw test
```

| Suite | Base de datos | Requiere |
|---|---|---|
| `AssignCourseHandlerTest`, `RegistrationHandlersTest` | Dobles en memoria (sin Spring) | Nada |
| `PostgresEnrollmentApiIntegrationTest` | PostgreSQL 16 real con **Testcontainers** | Docker en ejecución; si no hay Docker la clase se **omite** |
| `H2EnrollmentApiIntegrationTest` | H2 en modo PostgreSQL (perfil `h2`) | Nada |

Las dos suites de integración ejecutan **las mismas pruebas** (`AbstractEnrollmentApiIntegrationTest`) y las mismas migraciones Flyway: flujo HTTP completo, rollback de la transacción de asignación, concurrencia sobre el último lugar, restricciones `UNIQUE`/`CHECK`, consulta por rango de fechas e intento de inyección SQL. La referencia es la de PostgreSQL; la de H2 permite verificar todo en equipos sin Docker.
