package com.academia.enrollment.shared.security;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuración de seguridad ({@code app.security.*}), que {@code application.yml} toma de variables
 * de entorno. {@link #validate()} detiene el arranque si algo falta o es inseguro.
 *
 * <p>No se usa {@code @Validated} a propósito: el informe de error de Spring Boot imprime el valor
 * rechazado, y aquí ese valor es un secreto.
 */
@ConfigurationProperties("app.security")
public record SecurityProperties(@DefaultValue Jwt jwt, @DefaultValue Users users) {

    static final int MIN_SECRET_BYTES = 32;
    static final int MAX_EXPIRATION_SECONDS = 3600;
    /** BCrypt solo procesa los primeros 72 bytes. */
    static final int MAX_PASSWORD_BYTES = 72;
    /** Prefijo de los valores de .env.example: son públicos, así que no se aceptan. */
    static final String PLACEHOLDER_PREFIX = "cambia-esto";

    public record Jwt(
            @DefaultValue("") String secret,
            @DefaultValue("") String issuer,
            @DefaultValue("0") long expirationSeconds) {

        @Override
        public String toString() {
            return "Jwt[issuer=" + issuer + ", expirationSeconds=" + expirationSeconds + "]";
        }
    }

    public record Users(@DefaultValue("") String adminPassword, @DefaultValue("") String userPassword) {

        @Override
        public String toString() {
            return "Users[***]";
        }
    }

    /**
     * @throws InvalidSecurityConfigurationException con todos los problemas, sin incluir valores
     */
    void validate() {
        List<String> problems = new ArrayList<>();

        if (jwt.secret().isBlank()) {
            problems.add("JWT_SECRET es obligatoria (mínimo " + MIN_SECRET_BYTES + " bytes).");
        } else if (bytes(jwt.secret()) < MIN_SECRET_BYTES) {
            problems.add("JWT_SECRET es demasiado corta: HS256 exige al menos " + MIN_SECRET_BYTES + " bytes.");
        } else if (isPlaceholder(jwt.secret())) {
            problems.add("JWT_SECRET conserva el valor de ejemplo de .env.example, que es público.");
        }
        if (jwt.issuer().isBlank()) {
            problems.add("JWT_ISSUER no puede estar vacía.");
        }
        if (jwt.expirationSeconds() < 1 || jwt.expirationSeconds() > MAX_EXPIRATION_SECONDS) {
            problems.add("JWT_EXPIRATION_SECONDS debe estar entre 1 y " + MAX_EXPIRATION_SECONDS + ".");
        }
        checkPassword("APP_ADMIN_PASSWORD", users.adminPassword(), problems);
        checkPassword("APP_USER_PASSWORD", users.userPassword(), problems);

        if (!problems.isEmpty()) {
            throw new InvalidSecurityConfigurationException(problems);
        }
    }

    private static void checkPassword(String variable, String value, List<String> problems) {
        if (value.isBlank()) {
            problems.add(variable + " es obligatoria.");
        } else if (bytes(value) > MAX_PASSWORD_BYTES) {
            problems.add(variable + " no puede superar " + MAX_PASSWORD_BYTES + " bytes (límite de BCrypt).");
        } else if (isPlaceholder(value)) {
            problems.add(variable + " conserva el valor de ejemplo de .env.example, que es público.");
        }
    }

    private static boolean isPlaceholder(String value) {
        return value.startsWith(PLACEHOLDER_PREFIX);
    }

    private static int bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8).length;
    }
}
