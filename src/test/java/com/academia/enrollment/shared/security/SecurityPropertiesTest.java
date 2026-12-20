package com.academia.enrollment.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class SecurityPropertiesTest {

    private static final String SECRET = "clave-ficticia-de-al-menos-32-bytes";

    @Test
    @DisplayName("una configuración completa es válida")
    void acceptsCompleteConfiguration() {
        assertThatCode(() -> properties(SECRET, 1800, "clave-a", "clave-b").validate()).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("sin JWT_SECRET el contexto no arranca y el mensaje nombra la variable")
    void contextFailsWithoutSecret() {
        new ApplicationContextRunner()
                .withUserConfiguration(JwtConfig.class)
                // Sin envoltorio BeanCreationException: se valida antes de crear los beans.
                .run(context -> assertThat(context).getFailure()
                        .isInstanceOf(InvalidSecurityConfigurationException.class)
                        .hasMessageContaining("JWT_SECRET es obligatoria")
                        .hasMessageContaining("APP_ADMIN_PASSWORD es obligatoria"));
    }

    @Test
    @DisplayName("una clave de 31 bytes se rechaza sin mostrar su valor; una de 32 se acepta")
    void enforcesMinimumSecretLength() {
        String shortSecret = "x".repeat(31);
        assertThatThrownBy(() -> properties(shortSecret, 1800, "clave-a", "clave-b").validate())
                .hasMessageContaining("JWT_SECRET es demasiado corta")
                .hasMessageNotContaining(shortSecret);
        assertThatCode(() -> properties("x".repeat(32), 1800, "clave-a", "clave-b").validate())
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("los valores públicos de .env.example se rechazan")
    void rejectsPlaceholders() {
        assertThatThrownBy(() -> properties(
                "cambia-esto-por-un-secreto-de-32-bytes-o-mas", 1800, "cambia-esto-admin", "clave-b").validate())
                .hasMessageContaining("JWT_SECRET conserva el valor de ejemplo")
                .hasMessageContaining("APP_ADMIN_PASSWORD conserva el valor de ejemplo");
    }

    @Test
    @DisplayName("la expiración debe ser positiva y de una hora como máximo")
    void enforcesExpirationRange() {
        assertThatThrownBy(() -> properties(SECRET, 0, "clave-a", "clave-b").validate())
                .hasMessageContaining("JWT_EXPIRATION_SECONDS");
        assertThatThrownBy(() -> properties(SECRET, 3601, "clave-a", "clave-b").validate())
                .hasMessageContaining("JWT_EXPIRATION_SECONDS");
    }

    @Test
    @DisplayName("toString no expone secretos")
    void toStringHidesSecrets() {
        assertThat(properties(SECRET, 1800, "clave-a", "clave-b").toString())
                .doesNotContain(SECRET, "clave-a", "clave-b");
    }

    private static SecurityProperties properties(
            String secret, long expirationSeconds, String adminPassword, String userPassword) {
        return new SecurityProperties(
                new SecurityProperties.Jwt(secret, "emisor", expirationSeconds),
                new SecurityProperties.Users(adminPassword, userPassword));
    }
}
