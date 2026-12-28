# Guía de publicación de la imagen

Desde la raíz del repositorio, con Docker Desktop en ejecución.

## 1. Construir

```bash
docker build -t yennifer017/enrollment-api:1.0.0 .
```

## 2. Publicar

```bash
docker login
docker push yennifer017/enrollment-api:1.0.0
```

Compruebe en <https://hub.docker.com/r/yennifer017/enrollment-api/tags> que aparece la etiqueta `1.0.0` y que el repositorio es **público**. `latest` es opcional; el Compose no la usa.

## 3. Crear el `.env`

```bash
cp .env.example .env        # Windows: copy .env.example .env
```

Cambie **todos** los valores `cambia-esto...`. Para `JWT_SECRET`: `openssl rand -base64 48`. Si los puertos 8080 o 5433 están ocupados, cambie `APP_PORT` o `DB_PORT`.

## 4. Verificar desde Docker Hub

Borre la copia local para comprobar que se descarga la publicada:

```bash
docker compose down
docker image rm yennifer017/enrollment-api:1.0.0
docker compose up -d
docker compose ps                              # ambos "healthy"
curl http://localhost:8080/actuator/health     # {"status":"UP"} (use su APP_PORT)
docker compose logs --no-log-prefix backend    # líneas JSON
```

En PowerShell use `curl.exe` en lugar de `curl`.

## Publicar una versión nueva

No reutilice una etiqueta ya publicada. Cambie la versión en `pom.xml`, `docker-compose.yml`, el README y esta guía, y repita los pasos 1, 2 y 4.
