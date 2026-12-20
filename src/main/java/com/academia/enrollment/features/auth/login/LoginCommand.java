package com.academia.enrollment.features.auth.login;

/**
 * Command: entrada del caso de uso. No depende de tipos HTTP.
 */
public record LoginCommand(String usuario, String contrasena) {

    @Override
    public String toString() {
        return "LoginCommand[usuario=" + usuario + ", contrasena=***]";
    }
}
