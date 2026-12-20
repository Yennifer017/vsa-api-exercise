package com.academia.enrollment.shared.security;

import java.util.List;

/**
 * Falta una variable de seguridad o su valor no es aceptable. Detiene el arranque.
 * El mensaje nombra las variables, nunca sus valores.
 */
public class InvalidSecurityConfigurationException extends RuntimeException {

    public InvalidSecurityConfigurationException(List<String> problems) {
        super("Configuración de seguridad inválida: " + String.join(" ", problems));
    }
}
