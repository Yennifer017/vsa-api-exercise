package com.academia.enrollment.shared.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Asigna un identificador de correlación a cada petición y registra una línea con su resultado.
 *
 * <p>El identificador queda en el MDC (todas las líneas de log de la petición lo incluyen) y se devuelve
 * en el encabezado {@value #HEADER}. Va antes que los filtros de seguridad para cubrir también los 401 y 403.
 *
 * <p>Solo se registran método, ruta, estado y duración. Nunca el cuerpo, los encabezados (llevan el
 * token) ni los parámetros de consulta.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);
    private static final String HEALTH_PATH = "/actuator/health";

    /** Un valor recibido que no cumpla esto se descarta: podría falsificar líneas de log o llevar datos. */
    private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String correlationId = resolve(request.getHeader(HEADER));
        long start = System.nanoTime();
        boolean completed = false;
        MDC.put(MDC_KEY, correlationId);
        response.setHeader(HEADER, correlationId);
        try {
            chain.doFilter(request, response);
            completed = true;
        } finally {
            // Si la excepción sale de la cadena, el contenedor responderá 500 después de este filtro.
            logRequest(request, completed ? response.getStatus() : 500, start);
            MDC.remove(MDC_KEY);
        }
    }

    private static String resolve(String received) {
        return received != null && VALID_ID.matcher(received).matches() ? received : UUID.randomUUID().toString();
    }

    private static void logRequest(HttpServletRequest request, int status, long start) {
        String path = request.getRequestURI();
        if (status < 400 && HEALTH_PATH.equals(path)) {
            return; // El health check se consulta cada pocos segundos: solo interesa cuando falla.
        }
        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        log.atInfo()
                .addKeyValue("method", request.getMethod())
                .addKeyValue("path", path)
                .addKeyValue("status", status)
                .addKeyValue("durationMs", durationMs)
                .log("{} {} -> {} ({} ms)", request.getMethod(), path, status, durationMs);
    }
}
