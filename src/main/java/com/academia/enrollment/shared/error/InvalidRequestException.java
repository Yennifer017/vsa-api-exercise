package com.academia.enrollment.shared.error;

/**
 * La solicitud tiene una forma válida campo por campo, pero sus valores son incoherentes entre sí
 * (por ejemplo, un rango de fechas con {@code from} posterior a {@code to}).
 */
public class InvalidRequestException extends ApplicationException {

    public InvalidRequestException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
