package com.academia.enrollment.shared.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Errores que se producen en los filtros de seguridad, antes de Spring MVC: 401 (sin token o token
 * rechazado), 403 (falta el permiso) y URL rechazada por el firewall.
 *
 * <p>No escribe la respuesta: la delega en {@code GlobalExceptionHandler}, que ya construye todos
 * los errores de la API. Así el formato es el mismo por construcción.
 */
@Component
class ApiErrorSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler, RequestRejectedHandler {

    private final HandlerExceptionResolver resolver;

    ApiErrorSecurityHandlers(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex) {
        resolve(request, response, ex);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex) {
        resolve(request, response, ex);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, RequestRejectedException ex) {
        resolve(request, response, ex);
    }

    private void resolve(HttpServletRequest request, HttpServletResponse response, RuntimeException ex) {
        if (resolver.resolveException(request, response, null, ex) == null) {
            throw ex;
        }
    }
}
