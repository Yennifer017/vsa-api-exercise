package com.academia.enrollment.shared.error;

/**
 * Catálogo de códigos de error estables que expone la API en el campo {@code code}.
 */
public enum ErrorCode {

    // Entrada inválida / errores del protocolo
    VALIDATION_ERROR,
    MALFORMED_REQUEST,
    INVALID_DATE_RANGE,
    ENDPOINT_NOT_FOUND,
    METHOD_NOT_ALLOWED,
    UNSUPPORTED_MEDIA_TYPE,
    INTERNAL_ERROR,

    // Autenticación y autorización
    UNAUTHORIZED,
    TOKEN_INVALID,
    INVALID_CREDENTIALS,
    FORBIDDEN,

    // Recursos inexistentes
    STUDENT_NOT_FOUND,
    COURSE_NOT_FOUND,

    // Reglas de negocio
    DUPLICATE_STUDENT_CARNE,
    DUPLICATE_COURSE_CODE,
    COURSE_ALREADY_ASSIGNED,
    COURSE_FULL,

    // Restricción de la base de datos no asociada a una regla de negocio conocida
    DATA_INTEGRITY_VIOLATION
}
