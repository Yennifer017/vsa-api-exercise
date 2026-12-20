package com.academia.enrollment.shared.security;

import java.util.Map;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Usuarios semilla en memoria. Las contraseñas llegan del entorno y se convierten a BCrypt al
 * arrancar; aquí solo queda el hash.
 */
@Component
class InMemoryUserAccountRepository implements UserAccountRepository {

    static final String ADMIN_USERNAME = "admin";
    static final String ASSISTANT_USERNAME = "asistente";

    private final Map<String, UserAccount> accounts;

    InMemoryUserAccountRepository(SecurityProperties properties, PasswordEncoder passwordEncoder) {
        this.accounts = Map.of(
                ADMIN_USERNAME, new UserAccount(
                        ADMIN_USERNAME, passwordEncoder.encode(properties.users().adminPassword()), Role.ADMIN),
                ASSISTANT_USERNAME, new UserAccount(
                        ASSISTANT_USERNAME, passwordEncoder.encode(properties.users().userPassword()), Role.ASSISTANT));
    }

    @Override
    public Optional<UserAccount> findByUsername(String username) {
        return Optional.ofNullable(accounts.get(username));
    }
}
