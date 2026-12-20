package com.academia.enrollment.shared.security;

/** Claims propios del JWT, además de {@code sub}, {@code iss}, {@code iat} y {@code exp}. */
final class JwtClaims {

    static final String ROLE = "role";
    static final String PERMISSIONS = "permissions";

    private JwtClaims() {
    }
}
