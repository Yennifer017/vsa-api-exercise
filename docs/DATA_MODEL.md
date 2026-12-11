# Modelo de datos

Los datos se guardan **en memoria** (`ConcurrentHashMap`). No hay base de datos ni esquema SQL; este documento describe las entidades como si fueran tablas para facilitar una futura migración.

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
    }
    ENROLLMENT {
        long id PK
        instant fecha
        long estudianteId FK
        long cursoId FK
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
| `cupo` | `int` | sí | **Mayor que cero** | Agregado (enunciado de endpoints) |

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

- Solo las asignaciones `ACTIVA` **ocupan cupo** y cuentan para detectar un **curso repetido**.
- `GET /api/students/{id}/courses` lista únicamente las `ACTIVA`.
- La API actual solo **crea** asignaciones `ACTIVA`; no hay endpoint para cancelar. `CANCELADA` queda modelado y respetado por las reglas para evolución futura.

## Reglas de integridad

| Regla | Dónde se aplica | Error |
|---|---|---|
| Carné único | `RegisterStudentHandler` | 409 `DUPLICATE_STUDENT_CARNE` |
| Código de curso único | `RegisterCourseHandler` | 409 `DUPLICATE_COURSE_CODE` |
| Cupo > 0 | Bean Validation en `RegisterCourseRequest` | 400 `VALIDATION_ERROR` |
| Estudiante y curso existen | `AssignCourseHandler` | 404 `STUDENT_NOT_FOUND` / `COURSE_NOT_FOUND` |
| Curso no repetido para el estudiante | `AssignCourseHandler` | 409 `COURSE_ALREADY_ASSIGNED` |
| Hay cupo | `AssignCourseHandler` | 409 `COURSE_FULL` |

## Migración futura a base de datos

Equivalente relacional sugerido:

```sql
CREATE TABLE student (
  id        BIGINT PRIMARY KEY,
  carne     VARCHAR(30)  NOT NULL UNIQUE,   -- unicidad case-insensitive: índice sobre LOWER(carne)
  nombre    VARCHAR(100) NOT NULL,
  apellido  VARCHAR(100),
  correo    VARCHAR(150) NOT NULL
);

CREATE TABLE course (
  id          BIGINT PRIMARY KEY,
  codigo      VARCHAR(20)  NOT NULL UNIQUE, -- índice sobre LOWER(codigo)
  nombre      VARCHAR(150) NOT NULL,
  descripcion VARCHAR(500),
  cupo        INT NOT NULL CHECK (cupo > 0)
);

CREATE TABLE enrollment (
  id            BIGINT PRIMARY KEY,
  fecha         TIMESTAMP NOT NULL,
  estudiante_id BIGINT NOT NULL REFERENCES student(id),
  curso_id      BIGINT NOT NULL REFERENCES course(id),
  estado        VARCHAR(10) NOT NULL CHECK (estado IN ('ACTIVA','CANCELADA'))
);
-- Un estudiante no puede tener el mismo curso dos veces activo:
CREATE UNIQUE INDEX uq_enrollment_active ON enrollment (estudiante_id, curso_id) WHERE estado = 'ACTIVA';
```

Solo cambiarían los adaptadores de `shared/persistence`; los casos de uso dependen de los puertos.
