package com.academia.enrollment.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.academia.enrollment.shared.security.JwtTokenIssuer;
import com.academia.enrollment.shared.security.UserAccountRepository;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;

/**
 * Añade un token real de ADMIN a todas las solicitudes de {@code MockMvc}. El token pasa por la misma
 * validación que en producción (no se simula la autenticación).
 */
@TestConfiguration
class AdminTokenMockMvcConfig {

    @Bean
    MockMvcBuilderCustomizer adminToken(JwtTokenIssuer tokenIssuer, UserAccountRepository accounts) {
        String token = tokenIssuer.issue(accounts.findByUsername("admin").orElseThrow()).value();
        return builder -> builder.defaultRequest(
                get("/").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }
}
