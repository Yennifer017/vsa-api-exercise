package com.academia.enrollment.shared.persistence;

import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Identifica qué restricción de la base de datos provocó una {@link DataIntegrityViolationException},
 * para traducirla al error de negocio correspondiente.
 */
public final class ConstraintViolations {

    private ConstraintViolations() {
    }

    /**
     * @param constraintPrefix prefijo del nombre de la restricción (p. ej. {@code uq_student_carne}
     *                         reconoce tanto {@code uq_student_carne} como {@code uq_student_carne_lower})
     */
    public static boolean isViolationOf(DataIntegrityViolationException ex, String constraintPrefix) {
        String expected = constraintPrefix.toLowerCase(Locale.ROOT);
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException cve
                    && cve.getConstraintName() != null
                    && cve.getConstraintName().toLowerCase(Locale.ROOT).contains(expected)) {
                return true;
            }
            if (cause.getMessage() != null && cause.getMessage().toLowerCase(Locale.ROOT).contains(expected)) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return false;
    }
}
