# Etapa 1: compilar el jar (no hace falta Java ni Maven en el equipo)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
# El pom publica este contrato como /openapi.yaml
COPY docs/openapi.yaml ./docs/openapi.yaml
# Las pruebas se ejecutan fuera de la imagen: ./mvnw clean verify
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# Etapa 2: imagen final, solo con el JRE y el jar
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /build/target/enrollment-api-*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
