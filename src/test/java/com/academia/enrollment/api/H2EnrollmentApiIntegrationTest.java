package com.academia.enrollment.api;

import org.springframework.test.context.ActiveProfiles;

/**
 * Suite de integración contra H2 en modo PostgreSQL (perfil {@code h2}, ver
 * {@code src/test/resources/application-h2.yml}). Ejecuta las mismas migraciones Flyway y no
 * requiere Docker. La referencia sigue siendo {@link PostgresEnrollmentApiIntegrationTest}.
 */
@ActiveProfiles("h2")
class H2EnrollmentApiIntegrationTest extends AbstractEnrollmentApiIntegrationTest {
}
