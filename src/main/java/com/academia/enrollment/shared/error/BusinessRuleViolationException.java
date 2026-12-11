package com.academia.enrollment.shared.error;

/**
 * Se violó una regla de negocio (unicidad, curso repetido, cupo agotado, etc.).
 */
public class BusinessRuleViolationException extends ApplicationException {

    public BusinessRuleViolationException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
