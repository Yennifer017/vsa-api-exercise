# Arquitectura

## Vertical Slice Architecture (VSA)

En lugar de organizar el código por capas técnicas (`controllers/`, `services/`, `repositories/`), se organiza **por caso de uso**. Cada *slice* agrupa todo lo necesario para atender una operación, de la petición HTTP a la regla de negocio. Cambiar o añadir una operación toca un solo paquete.

```
com.academia.enrollment
├── features/                              <- un paquete por slice
│   ├── auth/login/                        <- comprueba credenciales y emite el JWT
│   ├── students/registerstudent/
│   ├── courses/registercourse/
│   ├── courses/listcoursestudents/        <- incluye su propia consulta JPQL (CourseStudentsReader)
│   └── enrollments/
│       ├── assigncourse/
│       └── liststudentcourses/
├── shared/                                <- solo lo realmente compartido
│   ├── domain/        Student, Course, Enrollment, EnrollmentStatus + puertos (interfaces de repositorio)
│   ├── persistence/   Entidades JPA + adaptadores Jpa*Repository que implementan los puertos
│   ├── error/         ErrorCode y excepciones de aplicación (sin HTTP)
│   ├── web/           ApiError, FieldViolation, GlobalExceptionHandler (traducción a HTTP), CorrelationIdFilter
│   ├── security/      Cadena de filtros, permisos, JWT, usuarios semilla, 401/403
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

features/auth/login/LoginHandler ──▶ shared/security (UserAccountRepository, JwtTokenIssuer)
```

- Un slice **no depende de otro slice**. Si dos slices necesitan lo mismo, ese elemento sube a `shared/`.
- `shared/domain` no depende de Spring ni de HTTP.
- `shared/error` (excepciones de aplicación) no depende de HTTP; `shared/web` las traduce a respuestas.
- Los casos de uso dependen de **interfaces** (`StudentRepository`, ...), no de la persistencia concreta. El paso de memoria a PostgreSQL solo agregó adaptadores JPA en `shared/persistence`; los contratos de los slices no cambiaron.
- Las entidades JPA (`*Entity`) no salen de `shared/persistence`: los adaptadores las convierten a los `record`s del dominio. La excepción deliberada es la consulta de lectura de un slice (`CourseStudentsReader`), que proyecta directamente a un `record` propio del slice.

## Manejo de errores

`GlobalExceptionHandler` (`@RestControllerAdvice`, extiende `ResponseEntityExceptionHandler`) convierte **cualquier** excepción en un `ApiError` con el mismo formato:

| Origen | HTTP | `code` |
|---|---|---|
| Bean Validation (`@Valid`) | 400 | `VALIDATION_ERROR` (+ `violations[]`) |
| JSON ilegible, id de ruta no numérico | 400 | `MALFORMED_REQUEST` |
| `InvalidRequestException` | 400 | `INVALID_DATE_RANGE` |
| Sin token (filtros de seguridad) | 401 | `UNAUTHORIZED` |
| Token inválido, expirado o de otro emisor | 401 | `TOKEN_INVALID` |
| `InvalidCredentialsException` (login) | 401 | `INVALID_CREDENTIALS` |
| `AccessDeniedException` | 403 | `FORBIDDEN` |
| `ResourceNotFoundException` | 404 | `STUDENT_NOT_FOUND`, `COURSE_NOT_FOUND` |
| `BusinessRuleViolationException` | 409 | `DUPLICATE_STUDENT_CARNE`, `DUPLICATE_COURSE_CODE`, `COURSE_ALREADY_ASSIGNED`, `COURSE_FULL` |
| `DataIntegrityViolationException` no traducida por el caso de uso | 409 | `DATA_INTEGRITY_VIOLATION` |
| Ruta inexistente / método / tipo de contenido | 404 / 405 / 415 | `ENDPOINT_NOT_FOUND` / `METHOD_NOT_ALLOWED` / `UNSUPPORTED_MEDIA_TYPE` |
| Cualquier otra | 500 | `INTERNAL_ERROR` (sin filtrar detalles internos) |

## Seguridad

```
Solicitud ─▶ BearerTokenAuthenticationFilter ─▶ AuthorizationFilter ─▶ Spring MVC ─▶ slice
                 │ token rechazado                  │ sin token / sin permiso
                 └───────────────┬──────────────────┘
                                 ▼
          ApiErrorSecurityHandlers ─▶ GlobalExceptionHandler ─▶ ApiError (401 / 403)
```

- **Reglas centralizadas.** `SecurityConfig` contiene la lista cerrada de rutas públicas y el permiso de cada operación. Los slices de negocio no conocen la seguridad. Lo que no tenga regla propia exige al menos un token válido.
- **Sin estado.** No hay sesión: cada solicitud se autentica solo con su token.
- **Validación del token** (`JwtConfig`): firma HS256, expiración (con 60 s de tolerancia de reloj) y emisor. El claim `permissions` se convierte en autoridades sin prefijo y `role` en `ROLE_<rol>`.
- **Un solo formato de error.** Los filtros actúan antes de Spring MVC, donde `@RestControllerAdvice` no llega. Por eso `ApiErrorSecurityHandlers` delega en el `HandlerExceptionResolver`, y `GlobalExceptionHandler` construye también el 401 y el 403. Además, si en el futuro se usa `@PreAuthorize`, su `AccessDeniedException` ya responde 403 y no 500.
- **Configuración.** `SecurityProperties` se valida antes de crear los beans, también antes de conectar a la base de datos. Si algo falta, el arranque se detiene con un mensaje que nombra la variable, nunca su valor.

## Observabilidad

- **`CorrelationIdFilter`** va antes que los filtros de seguridad, así que cubre también los 401 y 403. Pone `correlationId` en el MDC, lo devuelve en `X-Correlation-Id` y registra una línea por petición (método, ruta, estado, duración).
- **Log JSON** con el perfil `json` (`application-json.yml`); en texto plano sin él.
- **Actuator** expone solo `/actuator/health`. Ver D-25 y D-26 en [DECISIONS.md](DECISIONS.md).

## Persistencia, transacciones y concurrencia

- **PostgreSQL + JPA (Hibernate).** El esquema lo crea **Flyway** (`db/migration`); Hibernate solo lo valida (`ddl-auto: validate`).
- **Las reglas que dependen de los datos son restricciones de la base de datos**: `UNIQUE` de carné y de código (más índices sobre `LOWER(...)`), `UNIQUE (estudiante_id, curso_id)` y `CHECK (cupo_disponible >= 0)`. Los handlers conservan una verificación previa solo para responder con un error claro; si dos solicitudes compiten, la restricción decide y el handler traduce la violación al mismo `ErrorCode` (`ConstraintViolations`).
- **Asignar curso es una transacción** (`@Transactional` en `AssignCourseHandler`):
  1. `UPDATE course SET cupo_disponible = cupo_disponible - 1 WHERE id = :id AND cupo_disponible > 0`. Si no actualiza ninguna fila → `COURSE_FULL`. La sentencia bloquea la fila, así que dos transacciones no pueden tomar el mismo último lugar.
  2. `INSERT` de la asignación con la fecha actual.
  3. Cualquier excepción provoca **rollback** de ambos pasos.
- Ya no hay `synchronized`: la atomicidad la dan la transacción y las restricciones, y funciona con varias instancias de la aplicación.

## Contrato OpenAPI

El contrato es **contract-first**: `docs/openapi.yaml` se escribe a mano, se publica en `/openapi.yaml` (el `pom.xml` lo copia a `static/`) y Swagger UI (springdoc) lo muestra. Así los controladores quedan sin anotaciones de documentación. Ver [DECISIONS.md](DECISIONS.md) para el compromiso que implica.

## Cómo agregar un nuevo slice

1. Crear `features/<área>/<casodeuso>/`.
2. `Request` con restricciones de validación → `Command`.
3. `Handler` con las reglas de negocio, dependiendo solo de puertos de `shared/domain`.
4. `Response` y `Endpoint` (el único que usa tipos HTTP).
5. Lanzar `ResourceNotFoundException` / `BusinessRuleViolationException` con un `ErrorCode` nuevo si hace falta.
6. Declarar el permiso de la operación en `SecurityConfig` (y en `Permissions` / `Role` si es nuevo). Si es un `GET`, añadir la misma regla para `HEAD`.
7. Documentar en `docs/openapi.yaml` y añadir pruebas.

## Estrategia de pruebas

| Prueba | Alcance |
|---|---|
| `AssignCourseHandlerTest` | Caso de uso sin Spring: cada regla de negocio y el efecto de `CANCELADA` |
| `RegistrationHandlersTest` | Unicidad de carné y código, normalización |
| `PostgresEnrollmentApiIntegrationTest` | Suite de integración contra PostgreSQL real (Testcontainers; se omite sin Docker) |
| `H2EnrollmentApiIntegrationTest` | La misma suite contra H2 en modo PostgreSQL |
| `SecurityIntegrationTest` | Login, 401 (sin token, firma, expiración, emisor), 403 por permiso, rutas públicas y formato de error |
| `ObservabilityIntegrationTest` | Health check sin detalles, resto de Actuator cerrado, log JSON con correlación y sin datos sensibles |
| `SecurityPropertiesTest` | El arranque falla si falta un secreto o es inseguro |
| `GlobalExceptionHandlerSecurityTest` | Una excepción de seguridad dentro de Spring MVC no termina en 500 |
| `AbstractEnrollmentApiIntegrationTest` | Pruebas compartidas: HTTP con `MockMvc`, rollback, concurrencia, restricciones, rango de fechas, inyección SQL |
