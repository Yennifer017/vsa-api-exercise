package com.academia.enrollment.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Prueba de integración de punta a punta sobre HTTP (contexto completo de Spring, datos en memoria).
 * Cada prueba usa carnés y códigos propios porque el contexto se comparte entre pruebas.
 */
@SpringBootTest
@AutoConfigureMockMvc
class EnrollmentApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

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

    private long createAndReadId(String path, String json) throws Exception {
        String response = mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }
}
