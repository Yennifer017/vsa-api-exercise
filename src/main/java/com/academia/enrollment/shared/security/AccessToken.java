package com.academia.enrollment.shared.security;

/**
 * Token emitido y su duración en segundos.
 */
public record AccessToken(String value, long expiresInSeconds) {

    @Override
    public String toString() {
        return "AccessToken[expiresInSeconds=" + expiresInSeconds + "]";
    }
}
