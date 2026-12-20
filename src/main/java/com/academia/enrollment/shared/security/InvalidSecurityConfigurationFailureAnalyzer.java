package com.academia.enrollment.shared.security;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

/**
 * Muestra "APPLICATION FAILED TO START" con la causa y la solución, en lugar de una traza.
 * Se registra en {@code META-INF/spring.factories}.
 */
class InvalidSecurityConfigurationFailureAnalyzer
        extends AbstractFailureAnalyzer<InvalidSecurityConfigurationException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, InvalidSecurityConfigurationException cause) {
        return new FailureAnalysis(
                cause.getMessage(),
                "Defina las variables de entorno o un archivo .env a partir de .env.example "
                        + "(README, sección \"Seguridad (Fase 4)\").",
                cause);
    }
}
