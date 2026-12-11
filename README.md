# Enrollment API

API REST de una unidad académica ficticia para **registrar estudiantes, registrar cursos y asignar cursos a estudiantes**.

- **Java 17+ · Spring Boot 3.5 · Maven Wrapper**
- **Vertical Slice Architecture (VSA)** con endpoints en estilo **REPR** (Request-Endpoint-Response) y un **Command** como entrada de cada caso de uso.
- **Datos en memoria** (sin base de datos): se pierden al detener la aplicación.
- Validación con **Jakarta Bean Validation**, errores **uniformes** y contrato **OpenAPI** con respuestas de éxito y de error.

## Requisitos

| Herramienta | Versión |
|---|---|
| JDK | 17 o superior (verifique con `java -version`) |
| Conexión a Internet | Solo la primera vez, para que el wrapper descargue Maven y las dependencias |

**No necesita instalar Maven**: el proyecto incluye Maven Wrapper (`mvnw` / `mvnw.cmd`).

## Compilar y arrancar (un solo comando)

Linux / macOS / Git Bash:

```bash
./mvnw spring-boot:run
```

Windows (CMD o PowerShell):

```bat
mvnw.cmd spring-boot:run
```

La API queda disponible en `http://localhost:8080`.

| Recurso | URL |
|---|---|
| API | `http://localhost:8080/api/...` |
| Swagger UI (probar endpoints) | `http://localhost:8080/swagger-ui.html` |
| Contrato OpenAPI | `http://localhost:8080/openapi.yaml` (fuente: [`docs/openapi.yaml`](docs/openapi.yaml)) |

Otros comandos útiles:

```bash
./mvnw test                      # pruebas unitarias y de integración
./mvnw package                   # genera target/enrollment-api-1.0.0.jar
java -jar target/enrollment-api-1.0.0.jar
```

> Si `./mvnw` no tiene permiso de ejecución al descomprimir el .zip: `chmod +x mvnw`.

## Prueba rápida con curl

```bash
# 1. Registrar estudiante  -> 201
curl -s -X POST localhost:8080/api/students -H 'Content-Type: application/json' \
  -d '{"carne":"2026-0001","nombre":"Ana","apellido":"López","correo":"ana@universidad.edu"}'

# 2. Registrar curso (cupo 1)  -> 201
curl -s -X POST localhost:8080/api/courses -H 'Content-Type: application/json' \
  -d '{"codigo":"MAT101","nombre":"Matemática I","descripcion":"Álgebra","cupo":1}'

# 3. Asignar curso 1 al estudiante 1  -> 201
curl -s -X POST localhost:8080/api/students/1/courses -H 'Content-Type: application/json' \
  -d '{"cursoId":1}'

# 4. Repetir la asignación  -> 409 COURSE_ALREADY_ASSIGNED
curl -s -X POST localhost:8080/api/students/1/courses -H 'Content-Type: application/json' \
  -d '{"cursoId":1}'

# 5. Cursos del estudiante  -> 200
curl -s localhost:8080/api/students/1/courses

# 6. Entrada inválida (cupo 0)  -> 400 VALIDATION_ERROR
curl -s -X POST localhost:8080/api/courses -H 'Content-Type: application/json' \
  -d '{"codigo":"X1","nombre":"X","cupo":0}'
```

En Windows PowerShell use `curl.exe` (no el alias `curl`) o, más simple, Swagger UI.

## Estructura

```
enrollment-api/
├── mvnw, mvnw.cmd, .mvn/            Maven Wrapper
├── pom.xml
├── docs/
│   ├── openapi.yaml                 Contrato OpenAPI (éxito y error)
│   ├── ARCHITECTURE.md              VSA, REPR y reglas de dependencia
│   ├── DATA_MODEL.md                Entidades, campos y restricciones
│   ├── API.md                       Endpoints, reglas, errores y ejemplos
│   └── DECISIONS.md                 Decisiones, supuestos y campos agregados
└── src/
    ├── main/java/com/academia/enrollment/
    │   ├── EnrollmentApplication.java
    │   ├── config/                  Beans de configuración (Clock)
    │   ├── shared/                  Núcleo compartido: dominio, puertos, persistencia en memoria, errores
    │   └── features/                Un paquete por slice (caso de uso)
    │       ├── students/registerstudent/
    │       ├── courses/registercourse/
    │       └── enrollments/
    │           ├── assigncourse/           <- slice REPR con Command
    │           └── liststudentcourses/
    └── test/java/...                Pruebas unitarias (casos de uso) e integración (HTTP)
```

Cada slice contiene todo lo suyo: `Request`, `Endpoint`, `Response`, `Command`/`Query` y `Handler` (caso de uso). Detalles en [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Documentación

- [Arquitectura](docs/ARCHITECTURE.md)
- [Modelo de datos](docs/DATA_MODEL.md)
- [API: endpoints, reglas y errores](docs/API.md)
- [Decisiones, supuestos y campos agregados](docs/DECISIONS.md)
- [Contrato OpenAPI](docs/openapi.yaml)

## Estado de verificación

Este proyecto se generó en un entorno **sin acceso a Maven Central**, por lo que no pudo compilarse con Spring Boot real ni arrancarse allí. Lo verificado:

- El código fuente compila (también con `--release 17`) contra stubs mínimos de Spring/Jakarta.
- La lógica de negocio de los casos de uso se ejecutó con un arnés (reglas, normalización y concurrencia del cupo).
- El contrato `docs/openapi.yaml` valida contra la especificación OpenAPI 3.0.3.
- El Maven Wrapper se probó descargando, extrayendo y ejecutando una distribución de Maven local.

**No verificado en ese entorno**: el arranque real de Spring Boot y la ejecución de las pruebas (`./mvnw test`). Si al probarlo localmente algo falla, ejecute `./mvnw test` y revise el primer error.
