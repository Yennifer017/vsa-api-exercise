# Arquitectura

## Vertical Slice Architecture (VSA)

En lugar de organizar el código por capas técnicas (`controllers/`, `services/`, `repositories/`), se organiza **por caso de uso**. Cada *slice* agrupa todo lo necesario para atender una operación, de la petición HTTP a la regla de negocio. Cambiar o añadir una operación toca un solo paquete.

```
com.academia.enrollment
├── features/                              <- un paquete por slice
│   ├── students/registerstudent/
│   ├── courses/registercourse/
│   └── enrollments/
│       ├── assigncourse/
│       └── liststudentcourses/
├── shared/                                <- solo lo realmente compartido
│   ├── domain/        Student, Course, Enrollment, EnrollmentStatus + puertos (interfaces de repositorio)
│   ├── persistence/   Adaptadores en memoria de los puertos
│   ├── error/         ErrorCode y excepciones de aplicación (sin HTTP)
│   ├── web/           ApiError, FieldViolation, GlobalExceptionHandler (traducción a HTTP)
│   └── util/          TextNormalizer
└── config/            Clock
```

## Anatomía de un slice (REPR)

**REPR = Request – Endpoint – Response.** El Endpoint es el único componente del slice que conoce HTTP.

```
 HTTP                                                        Dominio
  │                                                            ▲
  ▼                                                            │
Request ──(toCommand)──▶ Command ──▶ Handler (caso de uso) ──▶ Resultado
  ▲                                       │ aplica reglas         │
  │                                       ▼ y usa los puertos     │
Endpoint ◀───────────(from)── Response ◀──────────────────────────┘
```

| Pieza | Responsabilidad | ¿Conoce HTTP? |
|---|---|---|
| `XRequest` | Forma del cuerpo y restricciones de **Jakarta Bean Validation** | Solo anotaciones de validación |
| `XEndpoint` | `@RestController`: valida (`@Valid`), arma el Command, invoca el Handler, arma el Response y fija el código de estado | **Sí** |
| `XCommand` / `XQuery` | Entrada del caso de uso: objeto plano inmutable (`record`) | No |
| `XHandler` | **Caso de uso**: aplica las reglas de negocio, coordina repositorios, lanza excepciones de aplicación | **No** |
| `XResponse` | Forma de la respuesta JSON | No |

### Slice "Asignar curso" (`features/enrollments/assigncourse`)

```
AssignCourseRequest   { cursoId }                       (cuerpo)
AssignCourseCommand   (estudianteId, cursoId)           (id del estudiante viene de la ruta)
AssignCourseHandler   handle(command) -> Enrollment     (reglas de negocio)
AssignCourseResponse  { id, fecha, estudianteId, cursoId, estado }
AssignCourseEndpoint  POST /api/students/{id}/courses -> 201
```

`AssignCourseHandler` recibe un `AssignCourseCommand` y evalúa, en orden:

1. El estudiante existe → si no, `ResourceNotFoundException(STUDENT_NOT_FOUND)`.
2. El curso existe → si no, `ResourceNotFoundException(COURSE_NOT_FOUND)`.
3. El curso no está repetido → si no, `BusinessRuleViolationException(COURSE_ALREADY_ASSIGNED)`.
4. Hay cupo → si no, `BusinessRuleViolationException(COURSE_FULL)`.

El handler **no importa nada de `org.springframework.web` ni `org.springframework.http`**. Solo usa `@Service` para ser un bean. Por eso puede probarse sin Spring ni HTTP (ver `AssignCourseHandlerTest`).

## Reglas de dependencia

```
features/*/Endpoint ──▶ features/*/Handler ──▶ shared/domain (entidades + puertos)
                                                      ▲
                                  shared/persistence ─┘ (implementa los puertos)

shared/web (GlobalExceptionHandler) ──▶ shared/error
```

- Un slice **no depende de otro slice**. Si dos slices necesitan lo mismo, ese elemento sube a `shared/`.
- `shared/domain` no depende de Spring ni de HTTP.
- `shared/error` (excepciones de aplicación) no depende de HTTP; `shared/web` las traduce a respuestas.
- Los casos de uso dependen de **interfaces** (`StudentRepository`, ...), no de la persistencia concreta: cambiar la memoria por una base de datos solo implica nuevos adaptadores.

## Manejo de errores

`GlobalExceptionHandler` (`@RestControllerAdvice`, extiende `ResponseEntityExceptionHandler`) convierte **cualquier** excepción en un `ApiError` con el mismo formato:

| Origen | HTTP | `code` |
|---|---|---|
| Bean Validation (`@Valid`) | 400 | `VALIDATION_ERROR` (+ `violations[]`) |
| JSON ilegible, id de ruta no numérico | 400 | `MALFORMED_REQUEST` |
| `ResourceNotFoundException` | 404 | `STUDENT_NOT_FOUND`, `COURSE_NOT_FOUND` |
| `BusinessRuleViolationException` | 409 | `DUPLICATE_STUDENT_CARNE`, `DUPLICATE_COURSE_CODE`, `COURSE_ALREADY_ASSIGNED`, `COURSE_FULL` |
| Ruta inexistente / método / tipo de contenido | 404 / 405 / 415 | `ENDPOINT_NOT_FOUND` / `METHOD_NOT_ALLOWED` / `UNSUPPORTED_MEDIA_TYPE` |
| Cualquier otra | 500 | `INTERNAL_ERROR` (sin filtrar detalles internos) |

## Persistencia en memoria y concurrencia

Los repositorios usan `ConcurrentHashMap` y `AtomicLong` para generar ids. La verificación de unicidad (carné, código) y de cupo es un patrón *check-then-act*; para que sea atómico dentro de una instancia, los handlers que **escriben** son `synchronized`. Prueba realizada: 200 intentos simultáneos sobre un curso con cupo 5 producen exactamente 5 asignaciones.

Con una base de datos real, esa garantía la darían restricciones `UNIQUE` y transacciones; los handlers no necesitarían `synchronized`.

## Contrato OpenAPI

El contrato es **contract-first**: `docs/openapi.yaml` se escribe a mano, se publica en `/openapi.yaml` (el `pom.xml` lo copia a `static/`) y Swagger UI (springdoc) lo muestra. Así los controladores quedan sin anotaciones de documentación. Ver [DECISIONS.md](DECISIONS.md) para el compromiso que implica.

## Cómo agregar un nuevo slice

1. Crear `features/<área>/<casodeuso>/`.
2. `Request` con restricciones de validación → `Command`.
3. `Handler` con las reglas de negocio, dependiendo solo de puertos de `shared/domain`.
4. `Response` y `Endpoint` (el único que usa tipos HTTP).
5. Lanzar `ResourceNotFoundException` / `BusinessRuleViolationException` con un `ErrorCode` nuevo si hace falta.
6. Documentar en `docs/openapi.yaml` y añadir pruebas.

## Estrategia de pruebas

| Prueba | Alcance |
|---|---|
| `AssignCourseHandlerTest` | Caso de uso sin Spring: cada regla de negocio y el efecto de `CANCELADA` |
| `RegistrationHandlersTest` | Unicidad de carné y código, normalización |
| `EnrollmentApiIntegrationTest` | HTTP de punta a punta con `MockMvc`: códigos de estado, formato de error, flujo completo, `/openapi.yaml` |
