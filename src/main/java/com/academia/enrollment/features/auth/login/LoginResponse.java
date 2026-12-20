package com.academia.enrollment.features.auth.login;

import com.academia.enrollment.shared.security.AccessToken;

/**
 * Response: cuerpo HTTP devuelto por {@code POST /api/auth/login}.
 */
public record LoginResponse(String token, String tipo, long expiraEnSegundos) {

    static LoginResponse from(AccessToken accessToken) {
        return new LoginResponse(accessToken.value(), "Bearer", accessToken.expiresInSeconds());
    }

    /** Spring registra el cuerpo en los logs de depuración: el token no debe aparecer. */
    @Override
    public String toString() {
        return "LoginResponse[token=***, tipo=" + tipo + ", expiraEnSegundos=" + expiraEnSegundos + "]";
    }
}
