package com.academia.enrollment.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Autenticación y autorización de punta a punta: login, 401, 403 y rutas públicas.
 * Usa H2 porque el control de acceso no depende del motor de base de datos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.security.jwt.secret}")
    private String secret;

    @Value("${app.security.jwt.issuer}")
    private String issuer;

    @Value("${app.security.users.admin-password}")
    private String adminPassword;

    @Value("${app.security.users.user-password}")
    private String assistantPassword;

    // ---- Login ----------------------------------------------------------------------------

    @Test
    @DisplayName("login correcto: 200 con token, tipo Bearer, expiración y los claims esperados")
    void loginReturnsToken() throws Exception {
        String body = login("admin", adminPassword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnSegundos").value(900))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        String token = JsonPath.read(body, "$.token");
        String claims = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        assertThat(JsonPath.<String>read(claims, "$.sub")).isEqualTo("admin");
        assertThat(JsonPath.<String>read(claims, "$.iss")).isEqualTo(issuer);
        assertThat(JsonPath.<String>read(claims, "$.role")).isEqualTo("ADMIN");
        assertThat(JsonPath.<List<String>>read(claims, "$.permissions")).containsExactlyInAnyOrder(
                "students:write", "courses:write", "courses:read", "enrollments:write", "enrollments:read");
        long issuedAt = JsonPath.<Number>read(claims, "$.iat").longValue();
        long expiresAt = JsonPath.<Number>read(claims, "$.exp").longValue();
        assertThat(expiresAt - issuedAt).isEqualTo(900);
    }

    @ParameterizedTest(name = "usuario {0}")
    @ValueSource(strings = {"admin", "no-existe"})
    @DisplayName("login fallido: mismo 401 para contraseña incorrecta y usuario inexistente")
    void loginFailuresAreIndistinguishable(String username) throws Exception {
        expectProblem(login(username, "incorrecta"), 401, "Unauthorized", "INVALID_CREDENTIALS", "/api/auth/login")
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.detail").value("Usuario o contraseña incorrectos."));
    }

    @Test
    @DisplayName("login con contraseña de 72 caracteres multibyte (más de 72 bytes): 401, no 500")
    void loginWithPasswordOverBcryptLimit() throws Exception {
        login("admin", "ñ".repeat(72)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("login sin datos: 400 VALIDATION_ERROR")
    void loginRequiresFields() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.violations[*].field").value(containsInAnyOrder("usuario", "contrasena")));
    }

    // ---- 401 ------------------------------------------------------------------------------

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
        "POST, /api/students",
        "POST, /api/courses",
        "POST, /api/students/1/courses",
        "GET,  /api/students/1/courses",
        "GET,  /api/courses/MAT101/students",
        "GET,  /api/no-existe",
        "GET,  /api/auth/login"
    })
    @DisplayName("sin token: 401 UNAUTHORIZED en toda ruta no pública")
    void requiresToken(String method, String path) throws Exception {
        expectProblem(mockMvc.perform(MockMvcRequestBuilders.request(HttpMethod.valueOf(method), path)),
                401, "Unauthorized", "UNAUTHORIZED", path)
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
    }

    @Test
    @DisplayName("token ilegible: 401 TOKEN_INVALID")
    void rejectsMalformedToken() throws Exception {
        expectTokenRejected("esto-no-es-un-jwt");
    }

    @Test
    @DisplayName("token firmado con otra clave: 401 TOKEN_INVALID")
    void rejectsWrongSignature() throws Exception {
        expectTokenRejected(token("otra-clave-ficticia-de-al-menos-32-bytes", issuer, Instant.now().plusSeconds(600)));
    }

    @Test
    @DisplayName("token sin firma (alg=none): 401 TOKEN_INVALID")
    void rejectsUnsignedToken() throws Exception {
        String payload = token(secret, issuer, Instant.now().plusSeconds(600)).split("\\.")[1];
        String header = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        expectTokenRejected(header + "." + payload + ".");
    }

    @Test
    @DisplayName("token expirado: 401 TOKEN_INVALID")
    void rejectsExpiredToken() throws Exception {
        expectTokenRejected(token(secret, issuer, Instant.now().minus(10, ChronoUnit.MINUTES)));
    }

    @Test
    @DisplayName("token de otro emisor: 401 TOKEN_INVALID")
    void rejectsWrongIssuer() throws Exception {
        expectTokenRejected(token(secret, "otro-emisor", Instant.now().plusSeconds(600)));
    }

    @Test
    @DisplayName("control: el mismo token de prueba, con clave, emisor y expiración correctos, sí se acepta")
    void acceptsWellFormedTestToken() throws Exception {
        String valid = token(secret, issuer, Instant.now().plusSeconds(600));
        createCourse(valid, "SEC-CONTROL").andExpect(status().isCreated());
    }

    // ---- 403 ------------------------------------------------------------------------------

    @Test
    @DisplayName("token válido sin courses:write: 403 FORBIDDEN (no 500) en POST /api/courses")
    void forbidsCourseCreationWithoutPermission() throws Exception {
        expectProblem(createCourse(assistantToken(), "SEC-403"), 403, "Forbidden", "FORBIDDEN", "/api/courses");
    }

    @Test
    @DisplayName("el 403 se decide por el permiso: ni el rol ADMIN basta si el token no trae courses:write")
    void roleAloneIsNotEnough() throws Exception {
        String adminWithoutPermissions = token(secret, issuer, Instant.now().plusSeconds(600), List.of());
        createCourse(adminWithoutPermissions, "SEC-ROL").andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
        "POST, /api/students",
        "POST, /api/courses",
        "POST, /api/students/1/courses",
        "GET,  /api/students/1/courses",
        "HEAD, /api/students/1/courses",
        "GET,  /api/courses/MAT101/students",
        "HEAD, /api/courses/MAT101/students"
    })
    @DisplayName("token válido sin ningún permiso: 403 en todas las operaciones")
    void everyOperationRequiresPermission(String method, String path) throws Exception {
        String noPermissions = token(secret, issuer, Instant.now().plusSeconds(600), List.of());
        mockMvc.perform(MockMvcRequestBuilders.request(HttpMethod.valueOf(method), path)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + noPermissions))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("el asistente conserva sus otros permisos")
    void assistantKeepsOtherPermissions() throws Exception {
        String token = assistantToken();
        mockMvc.perform(post("/api/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"carne":"SEC-S1","nombre":"Ana","correo":"ana.sec@uni.edu"}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/students/{id}/courses", 987654)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    // ---- Acceso válido y rutas públicas ---------------------------------------------------

    @Test
    @DisplayName("token con courses:write: 201 en POST /api/courses, sin crear sesión")
    void createsCourseWithPermission() throws Exception {
        createCourse(tokenFor("admin", adminPassword), "SEC-201")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("SEC-201"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_CONTEXT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/openapi.yaml", "/swagger-ui/index.html", "/v3/api-docs", "/v3/api-docs/swagger-config"})
    @DisplayName("la documentación es pública")
    void docsArePublic(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("/swagger-ui.html es pública y redirige a la interfaz")
    void swaggerShortcutIsPublic() throws Exception {
        mockMvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mockMvc.perform(head("/api/no-existe")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("una URL rechazada por el firewall responde 400 con el formato uniforme")
    void firewallRejectionUsesUniformFormat() throws Exception {
        mockMvc.perform(get(java.net.URI.create("/api/students;x=1/courses")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    // ---- Utilidades -----------------------------------------------------------------------

    /** Comprueba el formato completo: miembros de Problem Details y extensiones propias. */
    private static ResultActions expectProblem(
            ResultActions result, int status, String title, String code, String path) throws Exception {
        return result
                .andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.instance").value(path))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.error").value(title))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.length()").value(10));
    }

    /** El motivo del rechazo no se revela: el detail es siempre el mismo. */
    private void expectTokenRejected(String token) throws Exception {
        expectProblem(createCourse(token, "SEC-401"), 401, "Unauthorized", "TOKEN_INVALID", "/api/courses")
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.detail").value("El token no es válido o ha expirado."));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuario\":\"%s\",\"contrasena\":\"%s\"}".formatted(username, password)));
    }

    private String tokenFor(String username, String password) throws Exception {
        String body = login(username, password)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body, "$.token");
    }

    private String assistantToken() throws Exception {
        return tokenFor("asistente", assistantPassword);
    }

    private ResultActions createCourse(String token, String code) throws Exception {
        return mockMvc.perform(post("/api/courses")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":\"%s\",\"nombre\":\"Seguridad\",\"cupo\":5}".formatted(code)));
    }

    private static String token(String secret, String issuer, Instant expiresAt) {
        return token(secret, issuer, expiresAt, List.of("courses:write"));
    }

    private static String token(String secret, String issuer, Instant expiresAt, List<String> permissions) {
        var key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("admin")
                .issuer(issuer)
                .issuedAt(expiresAt.minusSeconds(900))
                .expiresAt(expiresAt)
                .claim("role", "ADMIN")
                .claim("permissions", permissions)
                .build();
        return new NimbusJwtEncoder(new ImmutableSecret<>(key))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
