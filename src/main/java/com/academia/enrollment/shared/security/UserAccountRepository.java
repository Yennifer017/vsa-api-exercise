package com.academia.enrollment.shared.security;

import java.util.Optional;

/**
 * Puerto de consulta de usuarios. Hoy lo implementa {@link InMemoryUserAccountRepository}.
 */
public interface UserAccountRepository {

    Optional<UserAccount> findByUsername(String username);
}
