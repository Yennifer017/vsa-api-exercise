# Evidencia de la Fase 4

Respuestas **observadas** el 2026-12-19 (hora local; los encabezados `Date` están en UTC) al ejecutar `curl -i` contra la aplicación real:

- Jar generado con Maven (`enrollment-api-1.0.0.jar`), ejecutado en el puerto 18080.
- PostgreSQL 16 en un contenedor desechable, con base de datos vacía.
- `JWT_SECRET` y contraseñas aleatorias, creadas solo para esta ejecución y pasadas como variables de entorno.

Lo único editado es el token del login, recortado. En los comandos, `$ADMIN_TOKEN` y `$USER_TOKEN` son los tokens de `admin` y `asistente`.

| Escenario | Solicitud | Esperado | Observado |
|---|---|---|---|
| Acceso válido | `POST /api/courses` con token de `admin` | 201 | 201 |
| Acceso válido | `GET /api/courses/MAT101/students` con token de `admin` | 200 | 200 |
| Sin autenticación | `POST /api/courses` sin token | 401 | 401 |
| Sin autenticación | `POST /api/courses` con token inválido | 401 | 401 |
| Sin permiso | `POST /api/courses` con token de `asistente` | 403 | 403 |

## Login

```bash
curl -s -i -X POST http://localhost:18080/api/auth/login -H 'Content-Type: application/json' \
  -d "{\"usuario\":\"admin\",\"contrasena\":\"$APP_ADMIN_PASSWORD\"}"
```

```http
HTTP/1.1 200 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Sun, 20 Dec 2026 05:51:11 GMT

{"token":"eyJhbGciOiJIUzI1NiJ9...(recortado)","tipo":"Bearer","expiraEnSegundos":1800}
```

Contenido (claims) de los tokens de `admin` y `asistente`. El segundo no incluye `courses:write`:

```json
{"iss":"enrollment-api","sub":"admin","role":"ADMIN","exp":1797747672,"iat":1797745872,"permissions":["courses:read","courses:write","enrollments:read","enrollments:write","students:write"]}
{"iss":"enrollment-api","sub":"asistente","role":"ASSISTANT","exp":1797747672,"iat":1797745872,"permissions":["courses:read","enrollments:read","enrollments:write","students:write"]}
```

## 1. Acceso válido

```bash
curl -s -i -X POST http://localhost:18080/api/courses -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"codigo":"MAT101","nombre":"Matematica I","cupo":30}'
```

```http
HTTP/1.1 201 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Sun, 20 Dec 2026 05:51:14 GMT

{"id":1,"codigo":"MAT101","nombre":"Matematica I","descripcion":null,"cupo":30}
```

```bash
curl -s -i 'http://localhost:18080/api/courses/MAT101/students?from=2026-01-01&to=2026-12-31' \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

```http
HTTP/1.1 200 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Sun, 20 Dec 2026 05:51:15 GMT

[]
```

## 2. 401: sin autenticación válida

Sin token:

```bash
curl -s -i -X POST http://localhost:18080/api/courses -H 'Content-Type: application/json' \
  -d '{"codigo":"MAT101","nombre":"Matematica I","cupo":30}'
```

```http
HTTP/1.1 401 
WWW-Authenticate: Bearer
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Sun, 20 Dec 2026 05:51:15 GMT

{"type":"about:blank","title":"Unauthorized","status":401,"detail":"Se requiere autenticación con un token Bearer.","instance":"/api/courses","timestamp":"2026-12-20T05:51:15.594887Z","error":"Unauthorized","code":"UNAUTHORIZED","message":"Se requiere autenticación con un token Bearer.","path":"/api/courses"}
```

Token inválido:

```bash
curl -s -i -X POST http://localhost:18080/api/courses -H 'Authorization: Bearer token.no.valido' \
  -H 'Content-Type: application/json' \
  -d '{"codigo":"MAT101","nombre":"Matematica I","cupo":30}'
```

```http
HTTP/1.1 401 
WWW-Authenticate: Bearer
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Sun, 20 Dec 2026 05:51:15 GMT

{"type":"about:blank","title":"Unauthorized","status":401,"detail":"El token no es válido o ha expirado.","instance":"/api/courses","timestamp":"2026-12-20T05:51:15.826476100Z","error":"Unauthorized","code":"TOKEN_INVALID","message":"El token no es válido o ha expirado.","path":"/api/courses"}
```

Login con contraseña incorrecta:

```bash
curl -s -i -X POST http://localhost:18080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"usuario":"admin","contrasena":"incorrecta"}'
```

```http
HTTP/1.1 401 
WWW-Authenticate: Bearer
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Sun, 20 Dec 2026 05:51:16 GMT

{"type":"about:blank","title":"Unauthorized","status":401,"detail":"Usuario o contraseña incorrectos.","instance":"/api/auth/login","timestamp":"2026-12-20T05:51:16.311023200Z","error":"Unauthorized","code":"INVALID_CREDENTIALS","message":"Usuario o contraseña incorrectos.","path":"/api/auth/login"}
```

Los tokens expirados, firmados con otra clave o de otro emisor no se capturaron con curl; los cubre `SecurityIntegrationTest`.

## 3. 403: token válido sin `courses:write`

```bash
curl -s -i -X POST http://localhost:18080/api/courses -H "Authorization: Bearer $USER_TOKEN" \
  -H 'Content-Type: application/json' -d '{"codigo":"FIS101","nombre":"Fisica I","cupo":30}'
```

```http
HTTP/1.1 403 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Sun, 20 Dec 2026 05:51:16 GMT

{"type":"about:blank","title":"Forbidden","status":403,"detail":"No tiene permiso para realizar esta operación.","instance":"/api/courses","timestamp":"2026-12-20T05:51:16.683191600Z","error":"Forbidden","code":"FORBIDDEN","message":"No tiene permiso para realizar esta operación.","path":"/api/courses"}
```

El mismo token sí permite registrar estudiantes (`students:write`), así que el 403 se debe al permiso y no al token:

```bash
curl -s -i -X POST http://localhost:18080/api/students -H "Authorization: Bearer $USER_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"carne":"2026-0001","nombre":"Ana","correo":"ana@universidad.edu"}'
```

```http
HTTP/1.1 201 
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
Cache-Control: no-cache, no-store, max-age=0, must-revalidate
Pragma: no-cache
Expires: 0
X-Frame-Options: DENY
Content-Type: application/json
Transfer-Encoding: chunked
Date: Sun, 20 Dec 2026 05:51:16 GMT

{"id":1,"carne":"2026-0001","nombre":"Ana","apellido":null,"correo":"ana@universidad.edu"}
```

## Arranque sin una clave segura

Sin `JWT_SECRET` (el proceso termina con código 1):

```text
APPLICATION FAILED TO START
***************************

Description:

Configuración de seguridad inválida: JWT_SECRET es obligatoria (mínimo 32 bytes).

Action:

Defina las variables de entorno o un archivo .env a partir de .env.example (README, sección "Seguridad (Fase 4)").
```

Con una clave de 8 caracteres:

```text
APPLICATION FAILED TO START
***************************

Description:

Configuración de seguridad inválida: JWT_SECRET es demasiado corta: HS256 exige al menos 32 bytes.

Action:

Defina las variables de entorno o un archivo .env a partir de .env.example (README, sección "Seguridad (Fase 4)").
```
