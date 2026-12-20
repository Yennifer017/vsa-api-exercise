package com.academia.enrollment.shared.error;

/**
 * Usuario o contraseña incorrectos. El mensaje no distingue cuál de los dos falló.
 */
public class InvalidCredentialsException extends ApplicationException {

    public InvalidCredentialsException() {
        super(ErrorCode.INVALID_CREDENTIALS, "Usuario o contraseña incorrectos.");
    }
}
