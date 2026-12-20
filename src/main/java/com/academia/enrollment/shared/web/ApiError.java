package com.academia.enrollment.shared.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/**
 * Cuerpo uniforme de todas las respuestas de error de la API. Incluye los miembros estándar de
 * Problem Details (RFC 9457: {@code type}, {@code title}, {@code status}, {@code detail},
 * {@code instance}) y las extensiones propias. {@code error}, {@code message} y {@code path}
 * repiten {@code title}, {@code detail} e {@code instance}: se conservan por compatibilidad con
 * los clientes de las fases 1 a 3.
 *
 * @param type       tipo de problema; siempre {@code about:blank}, el motivo concreto va en {@code code}
 * @param title      descripción estándar del estado HTTP
 * @param status     código de estado HTTP
 * @param detail     mensaje legible para personas
 * @param instance   ruta de la solicitud
 * @param timestamp  instante UTC en que se produjo el error
 * @param error      igual que {@code title}
 * @param code       código estable de la API (ver {@code ErrorCode})
 * @param message    igual que {@code detail}
 * @param path       igual que {@code instance}
 * @param violations detalle por campo; solo presente en errores de validación
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        String type,
        String title,
        int status,
        String detail,
        String instance,
        Instant timestamp,
        String error,
        String code,
        String message,
        String path,
        List<FieldViolation> violations) {

    static ApiError of(
            Instant timestamp,
            int status,
            String title,
            String code,
            String detail,
            String instance,
            List<FieldViolation> violations) {
        return new ApiError(
                "about:blank", title, status, detail, instance, timestamp, title, code, detail, instance, violations);
    }
}
