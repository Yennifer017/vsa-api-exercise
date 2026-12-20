package com.academia.enrollment.features.auth.login;

import com.academia.enrollment.shared.error.InvalidCredentialsException;
import com.academia.enrollment.shared.security.AccessToken;
import com.academia.enrollment.shared.security.JwtTokenIssuer;
import com.academia.enrollment.shared.security.UserAccount;
import com.academia.enrollment.shared.security.UserAccountRepository;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Caso de uso: iniciar sesión. Comprueba las credenciales y emite un token.
 * Usuario inexistente y contraseña incorrecta producen el mismo error.
 */
@Service
public class LoginHandler {

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenIssuer tokenIssuer;
    private final String unknownUserHash;

    public LoginHandler(
            UserAccountRepository accounts, PasswordEncoder passwordEncoder, JwtTokenIssuer tokenIssuer) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.tokenIssuer = tokenIssuer;
        this.unknownUserHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public AccessToken handle(LoginCommand command) {
        UserAccount account = accounts.findByUsername(command.usuario()).orElse(null);

        // BCrypt se ejecuta aunque el usuario no exista: si no, el tiempo de respuesta lo delataría.
        String hash = account != null ? account.passwordHash() : unknownUserHash;
        boolean matches = passwordEncoder.matches(command.contrasena(), hash);

        if (account == null || !matches) {
            throw new InvalidCredentialsException();
        }
        return tokenIssuer.issue(account);
    }
}
