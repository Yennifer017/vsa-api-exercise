# Decisiones, supuestos y campos agregados

Registro de lo que se interpretó, se agregó o se decidió al construir el proyecto.

## Campos agregados u olvidados en el modelo original

El pedido inicial definía `Estudiante (id, nombre, apellido)`, `Curso (id, nombre, descripcion)` y `Asignación (id, fecha, id_estudiante, id_curso, estado)`. Los endpoints requeridos exigen además datos que ese modelo no tenía. Se **agregaron**:

| Entidad | Campo agregado | Motivo |
|---|---|---|
| Estudiante | `carne` | "Registrar estudiante (carné, nombre, correo)"; el carné es único |
| Estudiante | `correo` | Mismo enunciado |
| Curso | `codigo` | "Registrar curso (código, nombre, cupo)"; el código es único |
| Curso | `cupo` | Mismo enunciado; mayor que cero; base de la regla "hay cupo" |

<a id="d-1"></a>
## D-1 · Modelo unificado de los dos enunciados

Los dos enunciados no coinciden del todo (`apellido` y `descripcion` solo aparecen en el primero; `carné`, `correo`, `código`, `cupo` solo en el segundo). Se **unieron**:

- `apellido` y `descripcion` se conservan como **opcionales**, para que un cliente que envíe exactamente `(carné, nombre, correo)` o `(código, nombre, cupo)` no sea rechazado.
- `carne`, `correo`, `codigo` y `cupo` son obligatorios.

## D-2 · Nombres de campos en español, clases en inglés

El contrato JSON usa los nombres del enunciado sin tildes (`carne`, `nombre`, `apellido`, `correo`, `codigo`, `descripcion`, `cupo`, `fecha`, `estado`, `estudianteId`, `cursoId`). Las rutas (`/api/students`, `/api/courses`) y los nombres de clases/paquetes están en inglés, tal como las rutas del enunciado. El cuerpo para asignar usa `cursoId`.

## D-3 · Ids

`id` es un `Long` secuencial por entidad (1, 2, 3...), generado por el sistema. Es simple de usar en las rutas `/api/students/{id}/courses`. Con base de datos real se usaría la secuencia/identidad de la BD (o UUID).

## D-4 · Códigos HTTP

| Situación | HTTP | Motivo |
|---|---|---|
| Éxito en creación | 201 | Se crea un recurso |
| Entrada inválida (Bean Validation, JSON ilegible, id no numérico) | 400 | Error del cliente en la forma de la solicitud |
| Estudiante o curso inexistente | 404 | El recurso referenciado no existe |
| Carné/código duplicado, curso repetido, cupo agotado | 409 | La solicitud es válida pero **choca con el estado actual**; cada caso tiene su propio `code` |

Un curso inexistente referenciado en el **cuerpo** de la asignación también responde 404 (`COURSE_NOT_FOUND`), porque el enunciado lo trata como regla de existencia.

## D-5 · "Cupo mayor que cero" es validación de entrada

Se valida en el borde con `@Positive` (400 `VALIDATION_ERROR`), no en el caso de uso, porque es una restricción de forma del dato y no depende del estado del sistema. Las reglas que sí dependen del estado (unicidad, existencia, repetido, cupo disponible) viven en los casos de uso.

## D-6 · Semántica de `estado`

El modelo pedido incluye `estado`. Se definió `ACTIVA` y `CANCELADA`:

- Solo las `ACTIVA` ocupan cupo y cuentan como "curso repetido".
- Los listados muestran solo las `ACTIVA`.
- La API **no** incluye operación de cancelar (no se pidió). `CANCELADA` queda modelado y cubierto por una prueba unitaria para que la evolución futura no cambie las reglas.

## D-7 · Unicidad sin distinguir mayúsculas y con normalización

`carne` y `codigo` se comparan ignorando mayúsculas/minúsculas y se guardan sin espacios en los extremos (`" mat101 "` y `"MAT101"` son el mismo código). `nombre`, `apellido`, `descripcion` y `correo` también se recortan; si `apellido` o `descripcion` quedan vacíos se guardan como `null`. La unicidad del **correo** no se exige (no fue solicitada).

## D-8 · Fecha de la asignación

`fecha` es un `Instant` (fecha y hora UTC) en formato ISO-8601. Se obtiene de un `Clock` inyectado para poder fijarlo en pruebas.

## D-9 · Concurrencia en memoria

Los handlers que escriben son `synchronized` para que "verificar y guardar" sea atómico (unicidad y cupo). Es suficiente para una sola instancia con datos en memoria; con base de datos real se reemplaza por restricciones `UNIQUE` y transacciones. Detalle en [ARCHITECTURE.md](ARCHITECTURE.md#persistencia-en-memoria-y-concurrencia).

## D-10 · Contrato OpenAPI escrito a mano (contract-first)

`docs/openapi.yaml` es la fuente única del contrato, con ejemplos de éxito y de **cada** error. Se publica en `/openapi.yaml` y Swagger UI lo muestra.

- **Ventaja:** controladores limpios, sin anotaciones de documentación, y ejemplos de error detallados.
- **Costo:** si se cambia un endpoint hay que actualizar el YAML a mano. Para mitigarlo, `EnrollmentApiIntegrationTest` cubre los principales códigos de estado y `code` documentados.
- `springdoc` también expone `/v3/api-docs` (generado desde el código, sin los errores detallados); el contrato oficial es `/openapi.yaml`.

## D-11 · Tecnología

| Elemento | Elección | Motivo |
|---|---|---|
| Spring Boot | 3.5.16 | Rama 3.5 estable y madura; APIs conocidas |
| Java | 17 (compila y corre en 17+) | Baseline de Spring Boot 3; usa `record`s |
| Springdoc | 2.8.13 | Compatible con Spring Boot 3.5; solo para Swagger UI |
| Maven Wrapper | Maven 3.9.11, modo *script-only* | Sin `.jar` binario dentro del repositorio |

El Maven Wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`) se escribió a mano en modo *script-only* (descarga Maven la primera vez a `~/.m2/wrapper`). Es compatible con el wrapper estándar: puede regenerarse con `mvn wrapper:wrapper` si se prefiere la versión oficial. Soporta la variable `MVNW_REPOURL` para usar un espejo de Maven.

## Fuera de alcance (no se implementó)

- Persistencia real (los datos se pierden al reiniciar).
- Cancelar o eliminar asignaciones; editar o eliminar estudiantes y cursos.
- Listados generales (`GET /api/students`, `GET /api/courses`) y consulta por id.
- Paginación, autenticación/autorización, CORS, métricas.
- Unicidad de correo.
