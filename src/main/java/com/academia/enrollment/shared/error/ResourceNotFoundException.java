package com.academia.enrollment.shared.error;

/**
 * Un recurso referenciado por el caso de uso no existe.
 */
public class ResourceNotFoundException extends ApplicationException {

    public ResourceNotFoundException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
