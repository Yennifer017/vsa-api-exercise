package com.academia.enrollment.shared.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/**
 * Cuerpo uniforme de todas las respuestas de error de la API.
 *
 * @param timestamp  instante UTC en que se produjo el error
 * @param status     código de estado HTTP
 * @param error      descripción estándar del estado HTTP
 * @param code       código estable de la API (ver {@code ErrorCode})
 * @param message    mensaje legible para personas
 * @param path       ruta de la solicitud
 * @param violations detalle por campo; solo presente en errores de validación
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        List<FieldViolation> violations) {
}
