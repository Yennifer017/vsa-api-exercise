# Modelo de datos

Los datos se guardan en **PostgreSQL**. El esquema se versiona con **Flyway** en [`src/main/resources/db/migration/V1__init_schema.sql`](../src/main/resources/db/migration/V1__init_schema.sql) y [`db/vendor/{postgresql,h2}/V2__case_insensitive_unique.sql`](../src/main/resources/db/vendor/postgresql/V2__case_insensitive_unique.sql). Tablas: `student`, `course`, `enrollment`.

```mermaid
erDiagram
    STUDENT ||--o{ ENROLLMENT : "tiene"
    COURSE  ||--o{ ENROLLMENT : "recibe"
    STUDENT {
        long id PK
        string carne UK
        string nombre
        string apellido "opcional"
        string correo
    }
    COURSE {
        long id PK
        string codigo UK
        string nombre
        string descripcion "opcional"
        int cupo ">0"
        int cupo_disponible ">=0, <=cupo"
    }
    ENROLLMENT {
        long id PK
        instant fecha
        long estudiante_id FK "UK(estudiante_id, curso_id)"
        long curso_id FK
        enum estado "ACTIVA|CANCELADA"
    }
```

## Estudiante (`Student`)

| Campo | Tipo | Obligatorio | Restricciones | Origen |
|---|---|---|---|---|
| `id` | `Long` | auto | Único, secuencial desde 1, lo genera el sistema | Solicitado |
| `carne` | `String` | sí | **Único** (sin distinguir mayúsculas ni espacios extremos), máx. 30 | Agregado (enunciado de endpoints) |
| `nombre` | `String` | sí | máx. 100 | Solicitado |
| `apellido` | `String` | no | máx. 100 | Solicitado (opcional, ver [DECISIONS](DECISIONS.md#d-1)) |
| `correo` | `String` | sí | Formato de correo, máx. 150 | Agregado (enunciado de endpoints) |

## Curso (`Course`)

| Campo | Tipo | Obligatorio | Restricciones | Origen |
|---|---|---|---|---|
| `id` | `Long` | auto | Único, secuencial desde 1 | Solicitado |
| `codigo` | `String` | sí | **Único** (sin distinguir mayúsculas ni espacios extremos), máx. 20 | Agregado (enunciado de endpoints) |
| `nombre` | `String` | sí | máx. 150 | Solicitado |
| `descripcion` | `String` | no | máx. 500 | Solicitado (opcional) |
| `cupo` | `int` | sí | **Mayor que cero**; capacidad total | Agregado (enunciado de endpoints) |
| `cupoDisponible` (`cupo_disponible`) | `int` | auto | Empieza igual a `cupo`; cada asignación descuenta 1; **nunca negativo** (`CHECK >= 0`). No se expone en la API | Agregado (E3: lugares disponibles) |

## Asignación (`Enrollment`)

Relaciona un estudiante con un curso.

| Campo | Tipo | Obligatorio | Restricciones | Origen |
|---|---|---|---|---|
| `id` | `Long` | auto | Único, secuencial desde 1 | Solicitado |
| `fecha` | `Instant` | auto | Fecha y hora UTC del momento de la asignación | Solicitado |
| `estudianteId` | `Long` | sí | Debe existir un estudiante con ese id | Solicitado (`id_estudiante`) |
| `cursoId` | `Long` | sí | Debe existir un curso con ese id | Solicitado (`id_curso`) |
| `estado` | `EnrollmentStatus` | auto | `ACTIVA` (por defecto) o `CANCELADA` | Solicitado |

### Semántica del estado

- Solo las asignaciones `ACTIVA` **ocupan cupo** y aparecen en los listados (`GET /api/students/{id}/courses`, `GET /api/courses/{code}/students`).
- `UNIQUE (estudiante_id, curso_id)` aplica a **cualquier** estado: una asignación `CANCELADA` impide volver a asignar el mismo curso al mismo estudiante (ver [DECISIONS D-12](DECISIONS.md#d-12)).
- La API actual solo **crea** asignaciones `ACTIVA`; no hay endpoint para cancelar. `CANCELADA` queda modelado y respetado por las reglas para evolución futura.

## Reglas de integridad

| Regla | Restricción en la base de datos | Dónde se traduce | Error |
|---|---|---|---|
| Carné único | `uq_student_carne UNIQUE (carne)` + `uq_student_carne_lower` sobre `LOWER(carne)` | `RegisterStudentHandler` | 409 `DUPLICATE_STUDENT_CARNE` |
| Código de curso único | `uq_course_codigo UNIQUE (codigo)` + `uq_course_codigo_lower` sobre `LOWER(codigo)` | `RegisterCourseHandler` | 409 `DUPLICATE_COURSE_CODE` |
| Cupo > 0 | `ck_course_cupo_positivo CHECK (cupo > 0)` | Bean Validation en `RegisterCourseRequest` | 400 `VALIDATION_ERROR` |
| Lugares disponibles nunca negativos | `ck_course_cupo_disponible_no_negativo CHECK (cupo_disponible >= 0)` | `AssignCourseHandler` | 409 `COURSE_FULL` |
| Estudiante y curso existen | `fk_enrollment_student`, `fk_enrollment_course` | `AssignCourseHandler` | 404 `STUDENT_NOT_FOUND` / `COURSE_NOT_FOUND` |
| Un estudiante no se asigna dos veces al mismo curso | `uq_enrollment_student_course UNIQUE (estudiante_id, curso_id)` | `AssignCourseHandler` | 409 `COURSE_ALREADY_ASSIGNED` |
| Estado válido | `ck_enrollment_estado CHECK (estado IN ('ACTIVA','CANCELADA'))` | — | — |

Cualquier otra violación de restricción que no tenga traducción responde 409 `DATA_INTEGRITY_VIOLATION` (la transacción ya se revirtió).

## Índices

| Índice | Uso |
|---|---|
| `ix_enrollment_course_fecha (curso_id, fecha)` | `GET /api/courses/{code}/students?from&to` |
| Los de `UNIQUE` y claves primarias | Unicidad y búsquedas por id/carné/código |

## Migraciones

| Versión | Archivo | Contenido |
|---|---|---|
| V1 | `db/migration/V1__init_schema.sql` | Tablas, PK, FK, `UNIQUE`, `CHECK`, índice por fecha. SQL portable |
| V2 | `db/vendor/postgresql/V2__case_insensitive_unique.sql` | Índices únicos sobre `LOWER(carne)` y `LOWER(codigo)` |
| V2 | `db/vendor/h2/V2__case_insensitive_unique.sql` | Equivalente para H2 (solo pruebas sin Docker) con columnas calculadas |

`spring.flyway.locations = classpath:db/migration,classpath:db/vendor/{vendor}`: Spring Boot reemplaza `{vendor}` por el motor detectado. Una migración aplicada **no se edita**; los cambios van en una versión nueva (`V3__...`).
