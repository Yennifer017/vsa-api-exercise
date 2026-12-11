package com.academia.enrollment.features;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.academia.enrollment.features.courses.registercourse.RegisterCourseCommand;
import com.academia.enrollment.features.courses.registercourse.RegisterCourseHandler;
import com.academia.enrollment.features.students.registerstudent.RegisterStudentCommand;
import com.academia.enrollment.features.students.registerstudent.RegisterStudentHandler;
import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.Student;
import com.academia.enrollment.shared.error.BusinessRuleViolationException;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.persistence.InMemoryCourseRepository;
import com.academia.enrollment.shared.persistence.InMemoryStudentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de los casos de uso de registro (unicidad de carné y de código).
 */
class RegistrationHandlersTest {

    private final RegisterStudentHandler registerStudent =
            new RegisterStudentHandler(new InMemoryStudentRepository());
    private final RegisterCourseHandler registerCourse =
            new RegisterCourseHandler(new InMemoryCourseRepository());

    @Test
    @DisplayName("registra un estudiante, normaliza espacios y asigna id")
    void registersStudent() {
        Student student = registerStudent.handle(
                new RegisterStudentCommand("  2026-001 ", " Ana ", "   ", " ana@uni.edu "));

        assertThat(student.id()).isNotNull();
        assertThat(student.carne()).isEqualTo("2026-001");
        assertThat(student.nombre()).isEqualTo("Ana");
        assertThat(student.apellido()).isNull();
        assertThat(student.correo()).isEqualTo("ana@uni.edu");
    }

    @Test
    @DisplayName("rechaza un carné repetido sin distinguir mayúsculas")
    void rejectsDuplicateCarne() {
        registerStudent.handle(new RegisterStudentCommand("ab-1", "Ana", null, "ana@uni.edu"));

        assertThatThrownBy(() ->
                registerStudent.handle(new RegisterStudentCommand(" AB-1 ", "Luis", null, "luis@uni.edu")))
                .isInstanceOfSatisfying(
                        BusinessRuleViolationException.class,
                        ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.DUPLICATE_STUDENT_CARNE));
    }

    @Test
    @DisplayName("registra un curso y asigna id")
    void registersCourse() {
        Course course = registerCourse.handle(new RegisterCourseCommand(" MAT101 ", "Matemática I", "", 30));

        assertThat(course.id()).isNotNull();
        assertThat(course.codigo()).isEqualTo("MAT101");
        assertThat(course.descripcion()).isNull();
        assertThat(course.cupo()).isEqualTo(30);
    }

    @Test
    @DisplayName("rechaza un código de curso repetido sin distinguir mayúsculas")
    void rejectsDuplicateCourseCode() {
        registerCourse.handle(new RegisterCourseCommand("mat101", "Matemática I", null, 30));

        assertThatThrownBy(() ->
                registerCourse.handle(new RegisterCourseCommand("MAT101", "Otro", null, 10)))
                .isInstanceOfSatisfying(
                        BusinessRuleViolationException.class,
                        ex -> assertThat(ex.errorCode()).isEqualTo(ErrorCode.DUPLICATE_COURSE_CODE));
    }
}
