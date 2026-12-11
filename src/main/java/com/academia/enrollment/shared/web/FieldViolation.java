package com.academia.enrollment.shared.web;

/**
 * Detalle de un campo inválido dentro de un error de validación.
 *
 * @param field   nombre del campo del cuerpo de la solicitud
 * @param message motivo por el que el valor es inválido
 */
public record FieldViolation(String field, String message) {
}
