package com.academia.enrollment.features.auth.login;

import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint (REPR): traduce HTTP al Command, invoca el caso de uso y arma el Response.
 */
@RestController
public class LoginEndpoint {

    private final LoginHandler handler;

    public LoginEndpoint(LoginHandler handler) {
        this.handler = handler;
    }

    @PostMapping(
            path = "/api/auth/login",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public LoginResponse handle(@Valid @RequestBody LoginRequest request) {
        return LoginResponse.from(handler.handle(request.toCommand()));
    }
}
