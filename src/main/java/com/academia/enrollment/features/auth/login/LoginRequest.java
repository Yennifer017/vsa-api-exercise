package com.academia.enrollment.features.auth.login;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request: cuerpo HTTP de {@code POST /api/auth/login}.
 */
public record LoginRequest(

        @NotBlank(message = "es obligatorio")
        @Size(max = 50, message = "no debe exceder 50 caracteres")
        String usuario,

        @NotBlank(message = "es obligatorio")
        @Size(max = 72, message = "no debe exceder 72 caracteres")
        String contrasena) {

    LoginCommand toCommand() {
        return new LoginCommand(usuario, contrasena);
    }

    /** Spring registra los argumentos en los logs de depuración: la contraseña no debe aparecer. */
    @Override
    public String toString() {
        return "LoginRequest[usuario=" + usuario + ", contrasena=***]";
    }
}
