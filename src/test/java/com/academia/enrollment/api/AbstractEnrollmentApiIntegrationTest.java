package com.academia.enrollment.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.CourseRepository;
import com.academia.enrollment.shared.domain.Enrollment;
import com.academia.enrollment.shared.domain.EnrollmentRepository;
import com.academia.enrollment.shared.domain.EnrollmentStatus;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Prueba de integración de punta a punta sobre HTTP: contexto completo de Spring, JPA, migraciones
 * Flyway y base de datos real. La misma suite se ejecuta contra:
 * <ul>
 *   <li>{@link PostgresEnrollmentApiIntegrationTest}: PostgreSQL en un contenedor (Testcontainers).</li>
 *   <li>{@link H2EnrollmentApiIntegrationTest}: H2 en modo PostgreSQL, para equipos sin Docker.</li>
 * </ul>
 * Todas las solicitudes llevan un token de ADMIN ({@link AdminTokenMockMvcConfig}); el control de acceso
 * se prueba en {@link SecurityIntegrationTest}.
 * Cada prueba usa carnés y códigos propios porque la base de datos se comparte entre pruebas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(AdminTokenMockMvcConfig.class)
abstract class AbstractEnrollmentApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    // ---- Estudiantes ----------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/students registra un estudiante y responde 201")
    void registersStudent() throws Exception {
        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"carne":"IT-S1","nombre":"Ana","apellido":"López","correo":"ana@uni.edu"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.carne").value("IT-S1"))
                .andExpect(jsonPath("$.correo").value("ana@uni.edu"));
    }

    @Test
    @DisplayName("POST /api/students con carné repetido responde 409 DUPLICATE_STUDENT_CARNE")
    void rejectsDuplicateCarne() throws Exception {
        String body = """
                {"carne":"IT-S2","nombre":"Luis","correo":"luis@uni.edu"}
                """;
        createStudent(body);

        mockMvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("DUPLICATE_STUDENT_CARNE"))
                .andExpect(jsonPath("$.path").value("/api/students"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("POST /api/students con datos inválidos responde 400 VALIDATION_ERROR con el detalle por campo")
    void rejectsInvalidStudent() throws Exception {
        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"carne":"","nombre":"","correo":"no-es-un-correo"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.violations.length()").value(3));
    }

    @Test
    @DisplayName("POST con JSON mal formado responde 400 MALFORMED_REQUEST")
    void rejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{esto no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    // ---- Cursos ---------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/courses registra un curso y responde 201")
    void registersCourse() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"IT-C1","nombre":"Matemática I","descripcion":"Álgebra","cupo":30}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.codigo").value("IT-C1"))
                .andExpect(jsonPath("$.cupo").value(30));
    }

    @Test
    @DisplayName("POST /api/courses con cupo cero responde 400 VALIDATION_ERROR")
    void rejectsZeroCupo() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"IT-C2","nombre":"Física","cupo":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.violations[0].field").value("cupo"));
    }

    @Test
    @DisplayName("POST /api/courses con código repetido responde 409 DUPLICATE_COURSE_CODE")
    void rejectsDuplicateCourseCode() throws Exception {
        String body = """
                {"codigo":"IT-C3","nombre":"Química","cupo":10}
                """;
        createCourse(body);

        mockMvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_COURSE_CODE"));
    }

    // ---- Asignación de cursos -------------------------------------------------------------

    @Test
    @DisplayName("flujo completo: asignar, listar, curso repetido y cupo agotado")
    void assignsAndListsCourses() throws Exception {
        long studentId = createStudent("""
                {"carne":"IT-F1","nombre":"Ana","correo":"ana.f1@uni.edu"}
                """);
        long otherStudentId = createStudent("""
                {"carne":"IT-F2","nombre":"Luis","correo":"luis.f2@uni.edu"}
                """);
        long courseId = createCourse("""
                {"codigo":"IT-F-C1","nombre":"Programación","cupo":1}
                """);

        // 201: asignación exitosa
        mockMvc.perform(post("/api/students/{id}/courses", studentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoId\":" + courseId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.estudianteId").value(studentId))
                .andExpect(jsonPath("$.cursoId").value(courseId))
                .andExpect(jsonPath("$.estado").value("ACTIVA"))
                .andExpect(jsonPath("$.fecha").exists());

        // 409: curso repetido
        mockMvc.perform(post("/api/students/{id}/courses", studentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoId\":" + courseId + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_ALREADY_ASSIGNED"));

        // 409: cupo agotado (cupo = 1 y ya lo ocupa otro estudiante)
        mockMvc.perform(post("/api/students/{id}/courses", otherStudentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoId\":" + courseId + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_FULL"));

        // 200: listado de cursos del estudiante
        mockMvc.perform(get("/api/students/{id}/courses", studentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"))
                .andExpect(jsonPath("$[0].curso.id").value(courseId))
                .andExpect(jsonPath("$[0].curso.codigo").value("IT-F-C1"));

        // 200: el otro estudiante no tiene cursos
        mockMvc.perform(get("/api/students/{id}/courses", otherStudentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("asignar con estudiante inexistente responde 404 STUDENT_NOT_FOUND")
    void assignToUnknownStudent() throws Exception {
        long courseId = createCourse("""
                {"codigo":"IT-N-C1","nombre":"Historia","cupo":5}
                """);

        mockMvc.perform(post("/api/students/{id}/courses", 987654)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoId\":" + courseId + "}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("asignar con curso inexistente responde 404 COURSE_NOT_FOUND")
    void assignUnknownCourse() throws Exception {
        long studentId = createStudent("""
                {"carne":"IT-N1","nombre":"Marta","correo":"marta@uni.edu"}
                """);

        mockMvc.perform(post("/api/students/{id}/courses", studentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoId\":987654}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COURSE_NOT_FOUND"));
    }

    @Test
    @DisplayName("asignar sin cursoId responde 400 VALIDATION_ERROR")
    void assignWithoutCourseId() throws Exception {
        long studentId = createStudent("""
                {"carne":"IT-V1","nombre":"Sara","correo":"sara@uni.edu"}
                """);

        mockMvc.perform(post("/api/students/{id}/courses", studentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.violations[0].field").value("cursoId"));
    }

    @Test
    @DisplayName("listar cursos de un estudiante inexistente responde 404 STUDENT_NOT_FOUND")
    void listCoursesOfUnknownStudent() throws Exception {
        mockMvc.perform(get("/api/students/{id}/courses", 987654))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("asignar descuenta un lugar de cupo_disponible en la base de datos")
    void assignDecrementsAvailableSeats() throws Exception {
        long studentId = createStudent("""
                {"carne":"IT-D1","nombre":"Rosa","correo":"rosa.d1@uni.edu"}
                """);
        long courseId = createCourse("""
                {"codigo":"IT-D-C1","nombre":"Biología","cupo":3}
                """);

        assign(studentId, courseId).andExpect(status().isCreated());

        assertThat(availableSeats(courseId)).isEqualTo(2);
    }

    @Test
    @DisplayName("transacción: si falla el INSERT de la asignación se revierte también el descuento de cupo")
    void rollsBackSeatWhenEnrollmentInsertFails() throws Exception {
        long studentId = createStudent("""
                {"carne":"IT-R1","nombre":"Iván","correo":"ivan.r1@uni.edu"}
                """);
        long courseId = createCourse("""
                {"codigo":"IT-R-C1","nombre":"Lógica","cupo":2}
                """);
        // Una asignación CANCELADA previa no se detecta como "repetida" en la verificación previa
        // (solo mira ACTIVA), así que el caso de uso descuenta el lugar y luego el INSERT choca con
        // UNIQUE (estudiante_id, curso_id) dentro de la misma transacción.
        enrollmentRepository.save(new Enrollment(
                null, Instant.parse("2026-01-01T10:00:00Z"), studentId, courseId, EnrollmentStatus.CANCELADA));

        assign(studentId, courseId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_ALREADY_ASSIGNED"));

        // Rollback completo: el lugar descontado se devolvió y no hay asignación ACTIVA.
        assertThat(availableSeats(courseId)).isEqualTo(2);
        mockMvc.perform(get("/api/students/{id}/courses", studentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("sin cupo responde 409 COURSE_FULL y no deja cambios parciales")
    void courseFullLeavesNoPartialChanges() throws Exception {
        long first = createStudent("""
                {"carne":"IT-P1","nombre":"Eva","correo":"eva.p1@uni.edu"}
                """);
        long second = createStudent("""
                {"carne":"IT-P2","nombre":"Leo","correo":"leo.p2@uni.edu"}
                """);
        long courseId = createCourse("""
                {"codigo":"IT-P-C1","nombre":"Ética","cupo":1}
                """);
        assign(first, courseId).andExpect(status().isCreated());

        assign(second, courseId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_FULL"));

        assertThat(availableSeats(courseId)).isZero();
        mockMvc.perform(get("/api/students/{id}/courses", second))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("concurrencia: 10 solicitudes simultáneas sobre un curso con cupo 3 producen exactamente 3 asignaciones")
    void concurrentAssignmentsNeverExceedCapacity() throws Exception {
        long courseId = createCourse("""
                {"codigo":"IT-CC-C1","nombre":"Concurrencia","cupo":3}
                """);
        List<Long> studentIds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            studentIds.add(createStudent("""
                    {"carne":"IT-CC-%d","nombre":"E%d","correo":"cc%d@uni.edu"}
                    """.formatted(i, i, i)));
        }

        ExecutorService pool = Executors.newFixedThreadPool(studentIds.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (long studentId : studentIds) {
                Callable<Integer> call = () -> {
                    start.await();
                    return assign(studentId, courseId).andReturn().getResponse().getStatus();
                };
                results.add(pool.submit(call));
            }
            start.countDown();

            int created = 0;
            int conflicts = 0;
            for (Future<Integer> result : results) {
                int status = result.get();
                if (status == 201) {
                    created++;
                } else if (status == 409) {
                    conflicts++;
                }
            }
            assertThat(created).isEqualTo(3);
            assertThat(conflicts).isEqualTo(7);
            assertThat(availableSeats(courseId)).isZero();
        } finally {
            pool.shutdownNow();
        }
    }

    // ---- Restricciones del esquema (Flyway) ----------------------------------------------

    @Test
    @DisplayName("CHECK: la base de datos rechaza un cupo_disponible negativo")
    void databaseRejectsNegativeAvailableSeats() {
        assertThatThrownBy(() -> courseRepository.save(
                new Course(null, "IT-K-C1", "Negativo", null, 5, -1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("UNIQUE: la base de datos rechaza la misma pareja estudiante-curso dos veces")
    void databaseRejectsDuplicateEnrollment() throws Exception {
        long studentId = createStudent("""
                {"carne":"IT-U1","nombre":"Noa","correo":"noa.u1@uni.edu"}
                """);
        long courseId = createCourse("""
                {"codigo":"IT-U-C1","nombre":"Arte","cupo":5}
                """);
        Instant now = Instant.parse("2026-03-01T10:00:00Z");
        enrollmentRepository.save(new Enrollment(null, now, studentId, courseId, EnrollmentStatus.ACTIVA));

        assertThatThrownBy(() -> enrollmentRepository.save(
                new Enrollment(null, now, studentId, courseId, EnrollmentStatus.ACTIVA)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("UNIQUE: carné y código repetidos con otras mayúsculas responden 409")
    void uniquenessIsCaseInsensitive() throws Exception {
        createStudent("""
                {"carne":"it-ci1","nombre":"Ada","correo":"ada@uni.edu"}
                """);
        mockMvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content("""
                        {"carne":"IT-CI1","nombre":"Otra","correo":"otra@uni.edu"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_STUDENT_CARNE"));

        createCourse("""
                {"codigo":"it-ci-c1","nombre":"Cálculo","cupo":5}
                """);
        mockMvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content("""
                        {"codigo":"IT-CI-C1","nombre":"Otro","cupo":5}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_COURSE_CODE"));
    }

    // ---- Estudiantes de un curso por rango de fechas ------------------------------------

    @Test
    @DisplayName("GET /api/courses/{code}/students filtra por rango de fechas (ambos días inclusive, UTC)")
    void listsCourseStudentsByDateRange() throws Exception {
        long courseId = createCourse("""
                {"codigo":"IT-RG-C1","nombre":"Redes","cupo":10}
                """);
        long antes = createStudent("""
                {"carne":"IT-RG-0","nombre":"Antes","correo":"rg0@uni.edu"}
                """);
        long inicio = createStudent("""
                {"carne":"IT-RG-1","nombre":"Inicio","correo":"rg1@uni.edu"}
                """);
        long fin = createStudent("""
                {"carne":"IT-RG-2","nombre":"Fin","correo":"rg2@uni.edu"}
                """);
        long despues = createStudent("""
                {"carne":"IT-RG-3","nombre":"Despues","correo":"rg3@uni.edu"}
                """);
        long cancelada = createStudent("""
                {"carne":"IT-RG-4","nombre":"Cancelada","correo":"rg4@uni.edu"}
                """);
        saveEnrollment(antes, courseId, "2026-01-09T23:59:59Z", EnrollmentStatus.ACTIVA);
        saveEnrollment(inicio, courseId, "2026-01-10T00:00:00Z", EnrollmentStatus.ACTIVA);
        saveEnrollment(fin, courseId, "2026-01-20T23:59:59Z", EnrollmentStatus.ACTIVA);
        saveEnrollment(despues, courseId, "2026-01-21T00:00:00Z", EnrollmentStatus.ACTIVA);
        saveEnrollment(cancelada, courseId, "2026-01-15T12:00:00Z", EnrollmentStatus.CANCELADA);

        // El código se busca sin distinguir mayúsculas.
        mockMvc.perform(get("/api/courses/{code}/students", "it-rg-c1")
                        .param("from", "2026-01-10")
                        .param("to", "2026-01-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].estudiante.id").value(inicio))
                .andExpect(jsonPath("$[0].estudiante.carne").value("IT-RG-1"))
                .andExpect(jsonPath("$[0].fecha").value("2026-01-10T00:00:00Z"))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"))
                .andExpect(jsonPath("$[1].estudiante.id").value(fin));

        // Un solo día (from = to).
        mockMvc.perform(get("/api/courses/{code}/students", "IT-RG-C1")
                        .param("from", "2026-01-21")
                        .param("to", "2026-01-21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].estudiante.id").value(despues));

        // Rango sin asignaciones.
        mockMvc.perform(get("/api/courses/{code}/students", "IT-RG-C1")
                        .param("from", "2025-01-01")
                        .param("to", "2025-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("GET /api/courses/{code}/students incluye asignaciones hechas por la API")
    void listsStudentsAssignedThroughApi() throws Exception {
        long studentId = createStudent("""
                {"carne":"IT-RA-1","nombre":"Gael","correo":"gael@uni.edu"}
                """);
        long courseId = createCourse("""
                {"codigo":"IT-RA-C1","nombre":"Bases de datos","cupo":5}
                """);
        assign(studentId, courseId).andExpect(status().isCreated());

        mockMvc.perform(get("/api/courses/{code}/students", "IT-RA-C1")
                        .param("from", "2000-01-01")
                        .param("to", "2100-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].estudiante.id").value(studentId))
                .andExpect(jsonPath("$[0].estudiante.nombre").value("Gael"));
    }

    @Test
    @DisplayName("GET /api/courses/{code}/students con curso inexistente responde 404 COURSE_NOT_FOUND")
    void listStudentsOfUnknownCourse() throws Exception {
        mockMvc.perform(get("/api/courses/{code}/students", "NO-EXISTE")
                        .param("from", "2026-01-01")
                        .param("to", "2026-12-31"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COURSE_NOT_FOUND"));
    }

    @Test
    @DisplayName("inyección SQL en {code} se trata como texto literal: 404, sin filtrar datos")
    void codeIsBoundAsParameter() throws Exception {
        createCourse("""
                {"codigo":"IT-SQL-C1","nombre":"Seguridad","cupo":5}
                """);

        mockMvc.perform(get("/api/courses/{code}/students", "IT-SQL-C1' OR '1'='1")
                        .param("from", "2000-01-01")
                        .param("to", "2100-12-31"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COURSE_NOT_FOUND"));
    }

    @Test
    @DisplayName("GET /api/courses/{code}/students con from > to responde 400 INVALID_DATE_RANGE")
    void rejectsInvertedDateRange() throws Exception {
        mockMvc.perform(get("/api/courses/{code}/students", "IT-RG-C1")
                        .param("from", "2026-02-01")
                        .param("to", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_DATE_RANGE"));
    }

    @Test
    @DisplayName("GET /api/courses/{code}/students sin 'to' o con fecha inválida responde 400 MALFORMED_REQUEST")
    void rejectsMissingOrMalformedDates() throws Exception {
        mockMvc.perform(get("/api/courses/{code}/students", "IT-RG-C1")
                        .param("from", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));

        mockMvc.perform(get("/api/courses/{code}/students", "IT-RG-C1")
                        .param("from", "01/01/2026")
                        .param("to", "2026-12-31"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    // ---- Errores transversales ------------------------------------------------------------

    @Test
    @DisplayName("un id con formato inválido responde 400 MALFORMED_REQUEST")
    void rejectsNonNumericId() throws Exception {
        mockMvc.perform(get("/api/students/{id}/courses", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    @DisplayName("un método no permitido responde 405 METHOD_NOT_ALLOWED con el mismo formato de error")
    void rejectsUnsupportedMethod() throws Exception {
        mockMvc.perform(put("/api/students"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("el contrato OpenAPI se publica en /openapi.yaml")
    void servesOpenApiContract() throws Exception {
        mockMvc.perform(get("/openapi.yaml"))
                .andExpect(status().isOk());
    }

    // ---- Utilidades -----------------------------------------------------------------------

    private long createStudent(String json) throws Exception {
        return createAndReadId("/api/students", json);
    }

    private long createCourse(String json) throws Exception {
        return createAndReadId("/api/courses", json);
    }

    private org.springframework.test.web.servlet.ResultActions assign(long studentId, long courseId)
            throws Exception {
        return mockMvc.perform(post("/api/students/{id}/courses", studentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"cursoId\":" + courseId + "}"));
    }

    private int availableSeats(long courseId) {
        return courseRepository.findById(courseId).orElseThrow().cupoDisponible();
    }

    private void saveEnrollment(long studentId, long courseId, String fecha, EnrollmentStatus estado) {
        enrollmentRepository.save(new Enrollment(null, Instant.parse(fecha), studentId, courseId, estado));
    }

    private long createAndReadId(String path, String json) throws Exception {
        String response = mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }
}
