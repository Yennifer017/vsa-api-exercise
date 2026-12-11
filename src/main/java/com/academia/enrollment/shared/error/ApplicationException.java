package com.academia.enrollment.shared.error;

/**
 * Base de las excepciones que lanzan los casos de uso.
 * No depende de ningún tipo HTTP: la traducción a respuestas ocurre en la capa web.
 */
public abstract class ApplicationException extends RuntimeException {

    private final ErrorCode errorCode;

    protected ApplicationException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}
