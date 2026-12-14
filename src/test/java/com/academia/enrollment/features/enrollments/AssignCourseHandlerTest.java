package com.academia.enrollment.features.enrollments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.academia.enrollment.features.enrollments.assigncourse.AssignCourseCommand;
import com.academia.enrollment.features.enrollments.assigncourse.AssignCourseHandler;
import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.Enrollment;
import com.academia.enrollment.shared.domain.EnrollmentStatus;
import com.academia.enrollment.shared.domain.Student;
import com.academia.enrollment.shared.error.ApplicationException;
import com.academia.enrollment.shared.error.BusinessRuleViolationException;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.error.ResourceNotFoundException;
import com.academia.enrollment.shared.persistence.InMemoryCourseRepository;
import com.academia.enrollment.shared.persistence.InMemoryEnrollmentRepository;
import com.academia.enrollment.shared.persistence.InMemoryStudentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Prueba unitaria del caso de uso "Asignar curso": sin Spring ni HTTP,
 * solo Command -> reglas de negocio -> resultado o excepción.
 */
class AssignCourseHandlerTest {

    private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");

    private InMemoryStudentRepository students;
    private InMemoryCourseRepository courses;
    private InMemoryEnrollmentRepository enrollments;
    private AssignCourseHandler handler;

    @BeforeEach
    void setUp() {
        students = new InMemoryStudentRepository();
        courses = new InMemoryCourseRepository();
        enrollments = new InMemoryEnrollmentRepository();
        handler = new AssignCourseHandler(students, courses, enrollments, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Student newStudent(String carne) {
        return students.save(new Student(null, carne, "Ana", "López", carne + "@uni.edu"));
    }

    private Course newCourse(String codigo, int cupo) {
        return courses.save(new Course(null, codigo, "Curso " + codigo, null, cupo));
    }

    private static void assertFailsWith(
            ThrowingCallable call, Class<? extends ApplicationException> type, ErrorCode expectedCode) {
        assertThatThrownBy(call)
                .isInstanceOf(type)
                .isInstanceOfSatisfying(
                        ApplicationException.class,
                        ex -> assertThat(ex.errorCode()).isEqualTo(expectedCode));
    }

    @Test
    @DisplayName("asigna el curso y crea una asignación ACTIVA con la fecha actual")
    void assignsCourse() {
        Student student = newStudent("A001");
        Course course = newCourse("MAT101", 2);

        Enrollment result = handler.handle(new AssignCourseCommand(student.id(), course.id()));

        assertThat(result.id()).isNotNull();
        assertThat(result.estudianteId()).isEqualTo(student.id());
        assertThat(result.cursoId()).isEqualTo(course.id());
        assertThat(result.estado()).isEqualTo(EnrollmentStatus.ACTIVA);
        assertThat(result.fecha()).isEqualTo(NOW);
    }

    @Test
    @DisplayName("falla con STUDENT_NOT_FOUND si el estudiante no existe")
    void failsWhenStudentDoesNotExist() {
        Course course = newCourse("MAT101", 2);

        assertFailsWith(
                () -> handler.handle(new AssignCourseCommand(999L, course.id())),
                ResourceNotFoundException.class,
                ErrorCode.STUDENT_NOT_FOUND);
    }

    @Test
    @DisplayName("falla con COURSE_NOT_FOUND si el curso no existe")
    void failsWhenCourseDoesNotExist() {
        Student student = newStudent("A001");

        assertFailsWith(
                () -> handler.handle(new AssignCourseCommand(student.id(), 999L)),
                ResourceNotFoundException.class,
                ErrorCode.COURSE_NOT_FOUND);
    }

    @Test
    @DisplayName("falla con COURSE_ALREADY_ASSIGNED si el curso ya está asignado al estudiante")
    void failsWhenCourseIsAlreadyAssigned() {
        Student student = newStudent("A001");
        Course course = newCourse("MAT101", 5);
        handler.handle(new AssignCourseCommand(student.id(), course.id()));

        assertFailsWith(
                () -> handler.handle(new AssignCourseCommand(student.id(), course.id())),
                BusinessRuleViolationException.class,
                ErrorCode.COURSE_ALREADY_ASSIGNED);
    }

    @Test
    @DisplayName("falla con COURSE_FULL cuando se agotó el cupo")
    void failsWhenCourseIsFull() {
        Student first = newStudent("A001");
        Student second = newStudent("A002");
        Course course = newCourse("MAT101", 1);
        handler.handle(new AssignCourseCommand(first.id(), course.id()));

        assertFailsWith(
                () -> handler.handle(new AssignCourseCommand(second.id(), course.id())),
                BusinessRuleViolationException.class,
                ErrorCode.COURSE_FULL);
    }

    @Test
    @DisplayName("una asignación exitosa descuenta un lugar disponible del curso")
    void decrementsAvailableSeats() {
        Student student = newStudent("A001");
        Course course = newCourse("MAT101", 3);

        handler.handle(new AssignCourseCommand(student.id(), course.id()));

        assertThat(courses.findById(course.id()).orElseThrow().cupoDisponible()).isEqualTo(2);
    }

    @Test
    @DisplayName("sin cupo no se crea la asignación ni cambia el cupo disponible")
    void courseFullLeavesNoChanges() {
        Student first = newStudent("A001");
        Student second = newStudent("A002");
        Course course = newCourse("MAT101", 1);
        handler.handle(new AssignCourseCommand(first.id(), course.id()));

        assertFailsWith(
                () -> handler.handle(new AssignCourseCommand(second.id(), course.id())),
                BusinessRuleViolationException.class,
                ErrorCode.COURSE_FULL);

        assertThat(enrollments.findActiveByStudent(second.id())).isEmpty();
        assertThat(courses.findById(course.id()).orElseThrow().cupoDisponible()).isZero();
    }

    @Test
    @DisplayName("una asignación CANCELADA no ocupa cupo: otro estudiante puede tomar el lugar")
    void cancelledEnrollmentsDoNotTakeSeats() {
        Student cancelled = newStudent("A001");
        Student other = newStudent("A002");
        Course course = newCourse("MAT101", 1);
        enrollments.save(new Enrollment(null, NOW, cancelled.id(), course.id(), EnrollmentStatus.CANCELADA));

        Enrollment result = handler.handle(new AssignCourseCommand(other.id(), course.id()));

        assertThat(result.estado()).isEqualTo(EnrollmentStatus.ACTIVA);
    }

    @Test
    @DisplayName("UNIQUE (estudiante, curso): con una asignación CANCELADA no se puede volver a asignar el curso")
    void cancelledEnrollmentStillBlocksSameCourse() {
        Student student = newStudent("A001");
        Course course = newCourse("MAT101", 1);
        enrollments.save(new Enrollment(null, NOW, student.id(), course.id(), EnrollmentStatus.CANCELADA));

        assertFailsWith(
                () -> handler.handle(new AssignCourseCommand(student.id(), course.id())),
                BusinessRuleViolationException.class,
                ErrorCode.COURSE_ALREADY_ASSIGNED);
    }
}
