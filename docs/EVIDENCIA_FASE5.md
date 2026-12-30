# Evidencia de la Fase 5

Salidas **observadas** el 2026-12-30 (hora local; las marcas de tiempo están en UTC) con el `docker-compose.yml` del repositorio, una base vacía y un `.env` local con secretos aleatorios. Los puertos 18080 y 15433 son el `APP_PORT` y el `DB_PORT` de esa prueba.

La imagen se **descargó de Docker Hub**: antes de arrancar se borró la copia local.

## Imagen publicada

[`yennifer017/enrollment-api:1.0.0`](https://hub.docker.com/r/yennifer017/enrollment-api/tags), pública, `linux/amd64`.

```bash
docker image rm yennifer017/enrollment-api:1.0.0
docker compose pull backend
docker image inspect yennifer017/enrollment-api:1.0.0 --format '{{index .RepoDigests 0}}'
```

```text
Image yennifer017/enrollment-api:1.0.0 Pulled
yennifer017/enrollment-api@sha256:34f1f289d4ec68eda1035555edf45338b20b5b08a7cc95225dab422072d04dd0
```

El digest coincide con el que informa Docker Hub para la etiqueta `1.0.0`.

## Contenedores

`docker compose up -d` y `docker compose ps` (columnas resumidas):

```text
SERVICE    IMAGE                              STATUS                    PORTS
backend    yennifer017/enrollment-api:1.0.0   Up 27 seconds (healthy)   0.0.0.0:18080->8080/tcp
postgres   postgres:16-alpine                 Up 39 seconds (healthy)   0.0.0.0:15433->5432/tcp
```

El proceso no corre como root (`docker compose exec backend id`):

```text
uid=100(app) gid=101(app) groups=101(app)
```

## Health check

```bash
curl -i http://localhost:18080/actuator/health
```

```http
HTTP/1.1 200 
X-Correlation-Id: acd78ba6-dd8f-43dc-b741-909d4a5e3a10
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/vnd.spring-boot.actuator.v3+json
Transfer-Encoding: chunked
Date: Wed, 30 Dec 2026 22:42:40 GMT

{"status":"UP"}
```

Con PostgreSQL detenido (`docker compose stop postgres`), en 3,09 s:

```http
HTTP/1.1 503 
X-Correlation-Id: c05b15d5-2a46-4738-8854-c13e0b6f0fc9
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/vnd.spring-boot.actuator.v3+json
Transfer-Encoding: chunked
Date: Wed, 30 Dec 2026 22:42:49 GMT
Connection: close

{"status":"DOWN"}
```

Al volver a iniciar PostgreSQL, el health check regresó a `{"status":"UP"}` sin reiniciar el backend (pocos segundos después de que la base estuviera lista).

Resto de Actuator:

| Ruta | Sin token | Con token de `admin` |
|---|---|---|
| `/actuator` | 401 | 404 |
| `/actuator/env` | 401 | 404 |
| `/actuator/metrics` | 401 | 404 |

## Log JSON

Login, alta de curso y alta de estudiante, cada uno con su `X-Correlation-Id`:

```json
{"@timestamp":"2026-12-30T22:42:42.140104777Z","@version":"1","message":"POST /api/auth/login -> 200 (708 ms)","logger_name":"com.academia.enrollment.shared.web.CorrelationIdFilter","thread_name":"http-nio-8080-exec-5","level":"INFO","level_value":20000,"correlationId":"demo-login","method":"POST","path":"/api/auth/login","status":200,"durationMs":708}
{"@timestamp":"2026-12-30T22:42:43.004983344Z","@version":"1","message":"POST /api/courses -> 201 (688 ms)","logger_name":"com.academia.enrollment.shared.web.CorrelationIdFilter","thread_name":"http-nio-8080-exec-7","level":"INFO","level_value":20000,"correlationId":"demo-curso","method":"POST","path":"/api/courses","status":201,"durationMs":688}
{"@timestamp":"2026-12-30T22:42:43.251195107Z","@version":"1","message":"POST /api/students -> 201 (148 ms)","logger_name":"com.academia.enrollment.shared.web.CorrelationIdFilter","thread_name":"http-nio-8080-exec-9","level":"INFO","level_value":20000,"correlationId":"demo-alta","method":"POST","path":"/api/students","status":201,"durationMs":148}
```

Una sola petición con un error de base de datos (altas simultáneas del mismo estudiante): el mismo `correlationId` une el error con su respuesta 409. PostgreSQL informa la restricción, pero no los valores.

```json
{"@timestamp":"2026-12-30T22:43:14.101784722Z","@version":"1","message":"SQL Error: 0, SQLState: 23505","logger_name":"org.hibernate.engine.jdbc.spi.SqlExceptionHelper","thread_name":"http-nio-8080-exec-6","level":"WARN","level_value":30000,"correlationId":"demo-conc-2"}
{"@timestamp":"2026-12-30T22:43:14.116758822Z","@version":"1","message":"ERROR: duplicate key value violates unique constraint \"uq_student_carne\"","logger_name":"org.hibernate.engine.jdbc.spi.SqlExceptionHelper","thread_name":"http-nio-8080-exec-6","level":"ERROR","level_value":40000,"correlationId":"demo-conc-2"}
{"@timestamp":"2026-12-30T22:43:14.254561425Z","@version":"1","message":"POST /api/students -> 409 (256 ms)","logger_name":"com.academia.enrollment.shared.web.CorrelationIdFilter","thread_name":"http-nio-8080-exec-6","level":"INFO","level_value":20000,"correlationId":"demo-conc-2","method":"POST","path":"/api/students","status":409,"durationMs":256}
```

## Sin datos sensibles

Las 70 líneas del backend son JSON válido. Se buscaron en ellas un token emitido, las contraseñas de `admin`, `asistente` y la base de datos, `JWT_SECRET`, y el carné, nombre, apellido y correo de los estudiantes registrados: **ninguno aparece**. `ObservabilityIntegrationTest` comprueba lo mismo con la contraseña de `admin`, el token y los datos del estudiante.
