package com.academia.enrollment.shared.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Cadena de seguridad sin estado. Todas las reglas de acceso están aquí: rutas públicas (lista
 * cerrada), permiso de cada operación y, para lo demás, al menos un token válido.
 */
@Configuration
class SecurityConfig {

    private static final String[] PUBLIC_DOCS = {
        "/openapi.yaml", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"
    };

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            ApiErrorSecurityHandlers errorHandlers) throws Exception {
        return http
                // CSRF deshabilitado: la API no usa cookies ni sesión. La credencial es un Bearer token que
                // el cliente añade a mano, así que el navegador no puede enviarla en una petición forjada.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        // Reenvío interno a /error: sin esto, un error del contenedor se vería como 401.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        // Rutas públicas
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, PUBLIC_DOCS).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()

                        // Permiso por operación. Spring MVC atiende HEAD con el método GET: exige lo mismo.
                        .requestMatchers(HttpMethod.POST, "/api/courses")
                                .hasAuthority(Permissions.COURSES_WRITE)
                        .requestMatchers(HttpMethod.GET, "/api/courses/{code}/students")
                                .hasAuthority(Permissions.COURSES_READ)
                        .requestMatchers(HttpMethod.HEAD, "/api/courses/{code}/students")
                                .hasAuthority(Permissions.COURSES_READ)
                        .requestMatchers(HttpMethod.POST, "/api/students")
                                .hasAuthority(Permissions.STUDENTS_WRITE)
                        .requestMatchers(HttpMethod.POST, "/api/students/{id}/courses")
                                .hasAuthority(Permissions.ENROLLMENTS_WRITE)
                        .requestMatchers(HttpMethod.GET, "/api/students/{id}/courses")
                                .hasAuthority(Permissions.ENROLLMENTS_READ)
                        .requestMatchers(HttpMethod.HEAD, "/api/students/{id}/courses")
                                .hasAuthority(Permissions.ENROLLMENTS_READ)

                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(errorHandlers)
                        .accessDeniedHandler(errorHandlers))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(errorHandlers)
                        .accessDeniedHandler(errorHandlers))
                .build();
    }
}
