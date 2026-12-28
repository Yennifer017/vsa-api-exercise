package com.academia.enrollment.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.academia.enrollment.EnrollmentApplication;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Health check y log JSON con el perfil {@code json}, por HTTP real.
 *
 * <p>Arranca la aplicación a mano y no con {@code @SpringBootTest}: el sistema de log es global a la JVM
 * y, si otra prueba ya lo inició en texto plano, el perfil {@code json} no tendría efecto.
 */
@ExtendWith(OutputCaptureExtension.class)
class ObservabilityIntegrationTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private static ConfigurableApplicationContext context;
    private static String baseUrl;

    @BeforeAll
    static void start() {
        LoggingSystem.get(ObservabilityIntegrationTest.class.getClassLoader()).cleanUp();
        context = new SpringApplicationBuilder(EnrollmentApplication.class)
                .profiles("h2", "json")
                .run("--server.port=0", "--spring.datasource.url=jdbc:h2:mem:observability;MODE=PostgreSQL;"
                        + "DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1");
        baseUrl = "http://localhost:" + context.getEnvironment().getProperty("local.server.port");
    }

    @AfterAll
    static void stop() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    @DisplayName("/actuator/health es público y solo muestra el estado")
    void healthShowsOnlyStatus() throws Exception {
        HttpResponse<String> response = send(request("/actuator/health"));
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("{\"status\":\"UP\"}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator", "/actuator/env", "/actuator/info", "/actuator/metrics",
        "/actuator/loggers", "/actuator/heapdump", "/actuator/health/db"})
    @DisplayName("el resto de Actuator no existe: 401 sin token y 404 con token de admin")
    void otherEndpointsAreNotExposed(String path) throws Exception {
        assertThat(send(request(path)).statusCode()).isEqualTo(401);
        assertThat(send(request(path).header("Authorization", "Bearer " + adminToken())).statusCode())
                .isEqualTo(404);
    }

    @Test
    @DisplayName("cada petición deja una línea JSON con su correlationId, el mismo del encabezado")
    void logsJsonWithCorrelationId(CapturedOutput output) throws Exception {
        HttpResponse<String> response = send(
                request("/api/students/1/courses?correo=oculto@uni.edu").header("X-Correlation-Id", "prueba-123"));

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("X-Correlation-Id")).contains("prueba-123");
        JsonNode line = awaitLine(output, "prueba-123");
        assertThat(line.path("level").asText()).isEqualTo("INFO");
        assertThat(line.path("method").asText()).isEqualTo("GET");
        assertThat(line.path("path").asText()).isEqualTo("/api/students/1/courses");
        assertThat(line.path("status").asInt()).isEqualTo(401);
        assertThat(line.has("durationMs")).isTrue();
        assertThat(output.getOut()).doesNotContain("oculto@uni.edu");
    }

    @Test
    @DisplayName("sin encabezado, o con uno inválido, se genera un identificador distinto por petición")
    void generatesCorrelationId() throws Exception {
        String first = correlationId(send(request("/actuator/health")));
        String second = correlationId(send(request("/actuator/health")));
        String replaced = correlationId(send(request("/actuator/health").header("X-Correlation-Id", "a b{\"x\":1}")));
        assertThat(List.of(first, second, replaced)).doesNotHaveDuplicates()
                .allMatch(id -> id.matches("[0-9a-f-]{36}"));
    }

    @Test
    @DisplayName("ni la contraseña, ni el token, ni los datos del estudiante llegan al log")
    void doesNotLogSensitiveData(CapturedOutput output) throws Exception {
        String token = adminToken();
        HttpResponse<String> created = send(request("/api/students")
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("X-Correlation-Id", "alta-1")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"carne\":\"OBS-SECRETO\",\"nombre\":\"Zenobia\",\"correo\":\"zenobia@uni.edu\"}")));

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(awaitLine(output, "alta-1").path("status").asInt()).isEqualTo(201);
        assertThat(output.getAll())
                .doesNotContain(property("app.security.users.admin-password"), token,
                        "OBS-SECRETO", "Zenobia", "zenobia@uni.edu");
    }

    /** El log se escribe después de enviar la respuesta, así que puede tardar un instante. */
    private static JsonNode awaitLine(CapturedOutput output, String correlationId) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        do {
            for (String line : output.getOut().split("\\R")) {
                if (line.contains(correlationId)) {
                    JsonNode json = JSON.readTree(line);
                    assertThat(json.path("correlationId").asText()).isEqualTo(correlationId);
                    return json;
                }
            }
            Thread.sleep(20);
        } while (System.nanoTime() < deadline);
        throw new AssertionError("No hay línea de log con correlationId " + correlationId);
    }

    private static String adminToken() throws Exception {
        HttpResponse<String> response = send(request("/api/auth/login")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"usuario\":\"admin\",\"contrasena\":\"%s\"}"
                        .formatted(property("app.security.users.admin-password")))));
        assertThat(response.statusCode()).isEqualTo(200);
        return JSON.readTree(response.body()).path("token").asText();
    }

    private static String property(String name) {
        return context.getEnvironment().getRequiredProperty(name);
    }

    private static String correlationId(HttpResponse<String> response) {
        return response.headers().firstValue("X-Correlation-Id").orElseThrow();
    }

    private static HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path));
    }

    private static HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
