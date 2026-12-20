package com.academia.enrollment.shared.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Las excepciones de seguridad lanzadas dentro de Spring MVC (por ejemplo, por {@code @PreAuthorize})
 * no deben caer en el manejador genérico, que responde 500.
 */
class GlobalExceptionHandlerSecurityTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
            .setControllerAdvice(new GlobalExceptionHandler(Clock.systemUTC()))
            .build();

    @Test
    @DisplayName("AccessDeniedException dentro de MVC responde 403, no 500")
    void accessDeniedIsForbidden() throws Exception {
        mockMvc.perform(get("/denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("AuthenticationException dentro de MVC responde 401, no 500")
    void authenticationFailureIsUnauthorized() throws Exception {
        mockMvc.perform(get("/unauthenticated"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/denied")
        void denied() {
            throw new AccessDeniedException("interno");
        }

        @GetMapping("/unauthenticated")
        void unauthenticated() {
            throw new BadCredentialsException("interno");
        }
    }
}
