# Evidencia de la Fase 5

Salidas **observadas** el 2026-12-27 (hora local; las marcas de tiempo están en UTC) con el `docker-compose.yml` del repositorio, una base vacía y secretos aleatorios creados solo para esta ejecución. El puerto 28947 es el `APP_PORT` de esa prueba.

La imagen `yennifer017/enrollment-api:1.0.0` era la construida localmente con el `Dockerfile`, antes de subirla a Docker Hub.

## Contenedores

```text
backend yennifer017/enrollment-api:1.0.0 (healthy)
postgres postgres:16-alpine (healthy)
```

El proceso no corre como root (`docker compose exec backend id`):

```text
uid=100(app) gid=101(app) groups=101(app)
```

## Health check

```bash
curl -i http://localhost:28947/actuator/health
```

```http
HTTP/1.1 200 
X-Correlation-Id: fc200008-0158-452b-aa8d-fe6f0e9cf55e
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/vnd.spring-boot.actuator.v3+json
Transfer-Encoding: chunked
Date: Mon, 28 Dec 2026 00:36:38 GMT

{"status":"UP"}
```

Con PostgreSQL detenido (`docker compose stop postgres`), en 3,08 s:

```http
HTTP/1.1 503 
X-Correlation-Id: 5101613d-7240-4d69-8851-0122347a821b
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/vnd.spring-boot.actuator.v3+json
Transfer-Encoding: chunked
Date: Mon, 28 Dec 2026 00:36:52 GMT
Connection: close

{"status":"DOWN"}
```

Resto de Actuator:

| Ruta | Sin token | Con token de `admin` |
|---|---|---|
| `/actuator` | 401 | 404 |
| `/actuator/env` | 401 | 404 |
| `/actuator/metrics` | 401 | 404 |

## Log JSON

Login, alta de curso y alta de estudiante, cada uno con su `X-Correlation-Id`:

```json
{"@timestamp":"2026-12-28T00:36:41.57478257Z","@version":"1","message":"POST /api/auth/login -> 200 (1575 ms)","logger_name":"com.academia.enrollment.shared.web.CorrelationIdFilter","thread_name":"http-nio-8080-exec-3","level":"INFO","level_value":20000,"correlationId":"demo-login","method":"POST","path":"/api/auth/login","status":200,"durationMs":1575}
{"@timestamp":"2026-12-28T00:36:43.963008296Z","@version":"1","message":"POST /api/courses -> 201 (1316 ms)","logger_name":"com.academia.enrollment.shared.web.CorrelationIdFilter","thread_name":"http-nio-8080-exec-9","level":"INFO","level_value":20000,"correlationId":"demo-curso","method":"POST","path":"/api/courses","status":201,"durationMs":1316}
{"@timestamp":"2026-12-28T00:36:44.312252686Z","@version":"1","message":"POST /api/students -> 201 (148 ms)","logger_name":"com.academia.enrollment.shared.web.CorrelationIdFilter","thread_name":"http-nio-8080-exec-1","level":"INFO","level_value":20000,"correlationId":"demo-alta","method":"POST","path":"/api/students","status":201,"durationMs":148}
```

Una sola petición con un error de base de datos: el mismo `correlationId` une el error con su respuesta 409. PostgreSQL informa la restricción, pero no los valores.

```json
{"@timestamp":"2026-12-28T00:36:46.325026283Z","@version":"1","message":"SQL Error: 0, SQLState: 23505","logger_name":"org.hibernate.engine.jdbc.spi.SqlExceptionHelper","thread_name":"http-nio-8080-exec-3","level":"WARN","level_value":30000,"correlationId":"demo-conflicto"}
{"@timestamp":"2026-12-28T00:36:46.326450193Z","@version":"1","message":"ERROR: duplicate key value violates unique constraint \"uq_enrollment_student_course\"","logger_name":"org.hibernate.engine.jdbc.spi.SqlExceptionHelper","thread_name":"http-nio-8080-exec-3","level":"ERROR","level_value":40000,"correlationId":"demo-conflicto"}
{"@timestamp":"2026-12-28T00:36:46.366405152Z","@version":"1","message":"POST /api/students/1/courses -> 409 (420 ms)","logger_name":"com.academia.enrollment.shared.web.CorrelationIdFilter","thread_name":"http-nio-8080-exec-3","level":"INFO","level_value":20000,"correlationId":"demo-conflicto","method":"POST","path":"/api/students/1/courses","status":409,"durationMs":420}
```

## Sin datos sensibles

Las 61 líneas del backend son JSON válido. Se buscaron en ellas el token emitido, las contraseñas de `admin`, `asistente` y la base de datos, `JWT_SECRET`, y el carné, nombre y correo del estudiante registrado: **ninguno aparece**. `ObservabilityIntegrationTest` comprueba lo mismo con la contraseña de `admin`, el token y los datos del estudiante.
