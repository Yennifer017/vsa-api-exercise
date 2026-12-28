# API

Contrato formal: [`openapi.yaml`](openapi.yaml) (también en `http://localhost:8080/openapi.yaml` y en Swagger UI `http://localhost:8080/swagger-ui.html`).

- Formato: JSON (`Content-Type: application/json`) en solicitudes y respuestas.
- Campos de fecha: ISO-8601 en UTC, por ejemplo `2026-12-11T21:45:12.123Z`.
- Toda respuesta incluye `X-Correlation-Id`, el identificador de la petición en el log.
- Todas las operaciones, salvo el login y el health check, exigen `Authorization: Bearer <token>` y un permiso.
- Todos los errores usan el mismo cuerpo ([ver formato](#formato-de-error)).

## Resumen

| Método | Ruta | Descripción | Permiso | Éxito |
|---|---|---|---|---|
| POST | `/api/auth/login` | Iniciar sesión | público | 200 |
| POST | `/api/students` | Registrar estudiante | `students:write` | 201 |
| POST | `/api/courses` | Registrar curso | `courses:write` | 201 |
| POST | `/api/students/{id}/courses` | Asignar curso a un estudiante | `enrollments:write` | 201 |
| GET | `/api/students/{id}/courses` | Cursos del estudiante | `enrollments:read` | 200 |
| GET | `/api/courses/{code}/students?from=&to=` | Estudiantes de un curso por rango de fechas | `courses:read` | 200 |
| GET | `/actuator/health` | Estado del servicio (503 si falla) | público | 200 |

Además de las respuestas de cada sección, toda operación protegida puede responder:

| HTTP | Cuándo | `code` |
|---|---|---|
| 401 | No se envió token | `UNAUTHORIZED` |
| 401 | El token es inválido, expiró o es de otro emisor (no se indica cuál) | `TOKEN_INVALID` |
| 403 | El token es válido pero no incluye el permiso | `FORBIDDEN` |

El 401 incluye el encabezado `WWW-Authenticate: Bearer`. La autorización se evalúa antes que la validación y la existencia: sin permiso, la respuesta es 403 aunque el cuerpo sea inválido. Una ruta inexistente responde 401 sin token y 404 con token.

---

## POST /api/auth/login — Iniciar sesión

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| `usuario` | string | sí | no vacío, máx. 50 |
| `contrasena` | string | sí | no vacío, máx. 72 |

| HTTP | Cuándo | `code` |
|---|---|---|
| **200** | Devuelve `{ token, tipo, expiraEnSegundos }` | |
| 400 | Campos faltantes o JSON mal formado | `VALIDATION_ERROR` / `MALFORMED_REQUEST` |
| 401 | Usuario o contraseña incorrectos (no se indica cuál) | `INVALID_CREDENTIALS` |
| 415 | Cuerpo no es JSON | `UNSUPPORTED_MEDIA_TYPE` |

```json
{ "token": "eyJ...", "tipo": "Bearer", "expiraEnSegundos": 1800 }
```

No envíe un encabezado `Authorization` al iniciar sesión: si lleva un token vencido, la respuesta es 401 `TOKEN_INVALID`.

---

## POST /api/students — Registrar estudiante

**Regla:** el carné es único (sin distinguir mayúsculas ni espacios en los extremos).

Solicitud:

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| `carne` | string | sí | no vacío, máx. 30 |
| `nombre` | string | sí | no vacío, máx. 100 |
| `apellido` | string | no | máx. 100 |
| `correo` | string | sí | correo válido, máx. 150 |

```json
{ "carne": "2026-0001", "nombre": "Ana", "apellido": "López", "correo": "ana.lopez@universidad.edu" }
```

Respuestas:

| HTTP | Cuándo | `code` |
|---|---|---|
| **201** | Registrado. Devuelve `{ id, carne, nombre, apellido, correo }` | |
| 400 | Campos faltantes/inválidos o JSON mal formado | `VALIDATION_ERROR` / `MALFORMED_REQUEST` |
| 409 | Carné ya existe | `DUPLICATE_STUDENT_CARNE` |
| 415 | Cuerpo no es JSON | `UNSUPPORTED_MEDIA_TYPE` |

---

## POST /api/courses — Registrar curso

**Reglas:** el código es único (sin distinguir mayúsculas ni espacios en los extremos); el cupo es mayor que cero.

Solicitud:

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| `codigo` | string | sí | no vacío, máx. 20 |
| `nombre` | string | sí | no vacío, máx. 150 |
| `descripcion` | string | no | máx. 500 |
| `cupo` | entero | sí | **mayor que cero** |

```json
{ "codigo": "MAT101", "nombre": "Matemática I", "descripcion": "Álgebra y funciones", "cupo": 30 }
```

Respuestas:

| HTTP | Cuándo | `code` |
|---|---|---|
| **201** | Registrado. Devuelve `{ id, codigo, nombre, descripcion, cupo }` | |
| 400 | Campos faltantes/inválidos (p. ej. `cupo` ≤ 0) o JSON mal formado | `VALIDATION_ERROR` / `MALFORMED_REQUEST` |
| 409 | Código ya existe | `DUPLICATE_COURSE_CODE` |
| 415 | Cuerpo no es JSON | `UNSUPPORTED_MEDIA_TYPE` |

---

## POST /api/students/{id}/courses — Asignar curso

Asigna un curso al estudiante `{id}` creando una asignación en estado `ACTIVA`.

**Reglas (en este orden):** el estudiante existe → el curso existe → el curso no está repetido → hay cupo.

**Transacción:** descontar 1 lugar de `cupo_disponible` y registrar la asignación (con la fecha actual) ocurren en una sola transacción atómica. Si cualquier paso falla (sin cupo, curso repetido, restricción de la base de datos, error inesperado) se hace rollback completo y no queda ningún cambio parcial.

Solicitud:

| Campo | Tipo | Obligatorio | Validación |
|---|---|---|---|
| `cursoId` | entero | sí | mayor que cero |

```json
{ "cursoId": 1 }
```

Respuestas:

| HTTP | Cuándo | `code` |
|---|---|---|
| **201** | Asignado. Devuelve `{ id, fecha, estudianteId, cursoId, estado }` | |
| 400 | `cursoId` faltante o no positivo; JSON mal formado; `{id}` no numérico | `VALIDATION_ERROR` / `MALFORMED_REQUEST` |
| 404 | El estudiante no existe | `STUDENT_NOT_FOUND` |
| 404 | El curso no existe | `COURSE_NOT_FOUND` |
| 409 | El estudiante ya tiene el curso asignado (`UNIQUE (estudiante_id, curso_id)`) | `COURSE_ALREADY_ASSIGNED` |
| 409 | El curso no tiene cupo disponible | `COURSE_FULL` |
| 415 | Cuerpo no es JSON | `UNSUPPORTED_MEDIA_TYPE` |

Ejemplo de éxito:

```json
{ "id": 1, "fecha": "2026-12-11T21:45:12.123Z", "estudianteId": 1, "cursoId": 1, "estado": "ACTIVA" }
```

---

## GET /api/students/{id}/courses — Cursos del estudiante

**Regla:** el estudiante existe. Devuelve únicamente las asignaciones `ACTIVA`, en orden de asignación. Un estudiante sin cursos devuelve `[]`.

| HTTP | Cuándo | `code` |
|---|---|---|
| **200** | Lista de cursos (posiblemente vacía) | |
| 400 | `{id}` no numérico | `MALFORMED_REQUEST` |
| 404 | El estudiante no existe | `STUDENT_NOT_FOUND` |

```json
[
  {
    "asignacionId": 1,
    "fecha": "2026-12-11T21:45:12.123Z",
    "estado": "ACTIVA",
    "curso": { "id": 1, "codigo": "MAT101", "nombre": "Matemática I", "descripcion": "Álgebra y funciones", "cupo": 30 }
  }
]
```

---

## GET /api/courses/{code}/students — Estudiantes de un curso por rango de fechas

Lista los estudiantes con asignación `ACTIVA` en el curso `{code}` (sin distinguir mayúsculas) cuya fecha de asignación está entre `from` y `to`.

| Parámetro | Dónde | Obligatorio | Formato |
|---|---|---|---|
| `code` | ruta | sí | código del curso |
| `from` | query | sí | `yyyy-MM-dd`, inclusive |
| `to` | query | sí | `yyyy-MM-dd`, inclusive |

- Ambos días se incluyen completos, en UTC: `from 00:00:00Z ≤ fecha < (to + 1 día) 00:00:00Z`.
- Orden: fecha de asignación ascendente.
- La consulta es 100% parametrizada (JPQL con parámetros vinculados): ningún valor se concatena al SQL.

| HTTP | Cuándo | `code` |
|---|---|---|
| **200** | Lista de estudiantes (posiblemente vacía) | |
| 400 | Falta `from`/`to` o formato inválido | `MALFORMED_REQUEST` |
| 400 | `from` posterior a `to` | `INVALID_DATE_RANGE` |
| 404 | El curso no existe | `COURSE_NOT_FOUND` |

```json
[
  {
    "asignacionId": 1,
    "fecha": "2026-12-11T21:45:12.123Z",
    "estado": "ACTIVA",
    "estudiante": { "id": 1, "carne": "2026-0001", "nombre": "Ana", "apellido": "López", "correo": "ana.lopez@universidad.edu" }
  }
]
```

---

## Formato de error

Todas las respuestas 4xx/5xx tienen esta forma, con los miembros de Problem Details (RFC 9457) y extensiones propias. Se sirven como `application/json`, igual que en las fases anteriores:

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "El curso 'MAT101' no tiene cupo disponible.",
  "instance": "/api/students/2/courses",
  "timestamp": "2026-12-11T21:45:12.123Z",
  "error": "Conflict",
  "code": "COURSE_FULL",
  "message": "El curso 'MAT101' no tiene cupo disponible.",
  "path": "/api/students/2/courses"
}
```

En errores de validación se añade `violations`:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "La solicitud contiene datos inválidos.",
  "instance": "/api/courses",
  "timestamp": "2026-12-11T21:45:12.123Z",
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "La solicitud contiene datos inválidos.",
  "path": "/api/courses",
  "violations": [ { "field": "cupo", "message": "debe ser mayor que cero" } ]
}
```

| Campo | Descripción |
|---|---|
| `type` | Siempre `about:blank`; el motivo concreto está en `code` |
| `title` | Descripción estándar del código HTTP |
| `status` | Código HTTP |
| `detail` | Mensaje legible |
| `instance` | Ruta solicitada |
| `timestamp` | Instante UTC del error |
| `code` | Código estable de la API para que el cliente decida qué hacer (ver catálogo) |
| `error`, `message`, `path` | Iguales a `title`, `detail` e `instance`; se conservan por compatibilidad |
| `violations` | Solo en `VALIDATION_ERROR`: lista de `{ field, message }` |

### Catálogo de códigos

| `code` | HTTP | Significado |
|---|---|---|
| `VALIDATION_ERROR` | 400 | Algún campo no cumple las restricciones (ver `violations`) |
| `MALFORMED_REQUEST` | 400 | JSON ilegible, tipo de dato incorrecto, parámetro faltante o con formato inválido |
| `INVALID_DATE_RANGE` | 400 | En un rango de fechas, `from` es posterior a `to` |
| `UNAUTHORIZED` | 401 | Falta el token |
| `TOKEN_INVALID` | 401 | Token inválido, expirado o de otro emisor |
| `INVALID_CREDENTIALS` | 401 | Usuario o contraseña incorrectos |
| `FORBIDDEN` | 403 | El token no incluye el permiso necesario |
| `STUDENT_NOT_FOUND` | 404 | No existe el estudiante |
| `COURSE_NOT_FOUND` | 404 | No existe el curso |
| `ENDPOINT_NOT_FOUND` | 404 | La ruta no existe |
| `METHOD_NOT_ALLOWED` | 405 | Método HTTP no permitido en esa ruta |
| `UNSUPPORTED_MEDIA_TYPE` | 415 / 406 | Tipo de contenido no soportado |
| `DUPLICATE_STUDENT_CARNE` | 409 | Carné repetido |
| `DUPLICATE_COURSE_CODE` | 409 | Código de curso repetido |
| `COURSE_ALREADY_ASSIGNED` | 409 | El curso ya está asignado al estudiante |
| `COURSE_FULL` | 409 | No hay cupo en el curso |
| `DATA_INTEGRITY_VIOLATION` | 409 | Se violó una restricción de la base de datos no asociada a otra regla (la transacción se revirtió) |
| `INTERNAL_ERROR` | 500 | Error inesperado (el detalle solo queda en el log del servidor) |

## Ejemplos con curl

Vea la secuencia completa en el [README](../README.md#prueba-rápida-con-curl).
