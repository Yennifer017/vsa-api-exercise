package com.academia.enrollment.api;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Suite de integración contra PostgreSQL real (la misma imagen que docker-compose.yml), levantado
 * con Testcontainers. Flyway aplica las migraciones al iniciar. Si no hay Docker disponible, la
 * clase se omite (no falla) y la suite sigue cubierta por {@link H2EnrollmentApiIntegrationTest}.
 */
@Testcontainers(disabledWithoutDocker = true)
class PostgresEnrollmentApiIntegrationTest extends AbstractEnrollmentApiIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
}
