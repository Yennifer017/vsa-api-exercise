package com.academia.enrollment.shared.security;

/**
 * Usuario que puede iniciar sesión. Solo guarda el hash BCrypt de la contraseña.
 */
public record UserAccount(String username, String passwordHash, Role role) {

    @Override
    public String toString() {
        return "UserAccount[username=" + username + ", role=" + role + "]";
    }
}
