package com.academia.enrollment.shared.util;

/**
 * Utilidades mínimas de normalización de texto de entrada.
 */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    /** Elimina espacios al inicio y al final. */
    public static String strip(String value) {
        return value.strip();
    }

    /** Elimina espacios y devuelve null si el texto queda vacío o es null. */
    public static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }
}
