package com.academia.enrollment.features.enrollments.assigncourse;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.CourseRepository;
import com.academia.enrollment.shared.domain.Enrollment;
import com.academia.enrollment.shared.domain.EnrollmentRepository;
import com.academia.enrollment.shared.domain.EnrollmentStatus;
import com.academia.enrollment.shared.domain.Student;
import com.academia.enrollment.shared.domain.StudentRepository;
import com.academia.enrollment.shared.error.BusinessRuleViolationException;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.error.ResourceNotFoundException;
import com.academia.enrollment.shared.persistence.ConstraintViolations;
import java.time.Clock;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso: asignar un curso a un estudiante.
 *
 * <p>Aplica, en este orden, las reglas de negocio:
 * <ol>
 *   <li>El estudiante existe.</li>
 *   <li>El curso existe.</li>
 *   <li>El curso no está repetido (el estudiante no lo tiene asignado).</li>
 *   <li>Hay cupo disponible (se descuenta un lugar de {@code cupo_disponible}).</li>
 * </ol>
 *
 * <p><b>Transacción atómica:</b> descontar el lugar y registrar la asignación ocurren en una sola
 * transacción. Si cualquier paso falla (sin cupo, curso repetido, restricción de la base de datos
 * o error inesperado) se lanza una excepción no verificada y la transacción hace <i>rollback</i>
 * completo: no queda ni el lugar descontado ni la asignación.
 *
 * <p><b>Concurrencia:</b> el descuento es un {@code UPDATE ... WHERE cupo_disponible > 0} que bloquea
 * la fila del curso, así que dos solicitudes simultáneas no pueden tomar el mismo último lugar; además
 * {@code CHECK (cupo_disponible >= 0)} impide valores negativos y
 * {@code UNIQUE (estudiante_id, curso_id)} impide asignaciones repetidas aunque lleguen a la vez.
 *
 * <p>No depende de tipos HTTP: recibe un {@link AssignCourseCommand} y lanza excepciones de aplicación.
 */
@Service
public class AssignCourseHandler {

    private final StudentRepository students;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final Clock clock;

    public AssignCourseHandler(
            StudentRepository students,
            CourseRepository courses,
            EnrollmentRepository enrollments,
            Clock clock) {
        this.students = students;
        this.courses = courses;
        this.enrollments = enrollments;
        this.clock = clock;
    }

    @Transactional(rollbackFor = Exception.class)
    public Enrollment handle(AssignCourseCommand command) {
        Student student = students.findById(command.estudianteId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.STUDENT_NOT_FOUND,
                        "No existe un estudiante con id %d.".formatted(command.estudianteId())));

        Course course = courses.findById(command.cursoId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.COURSE_NOT_FOUND,
                        "No existe un curso con id %d.".formatted(command.cursoId())));

        if (enrollments.existsActiveByStudentAndCourse(student.id(), course.id())) {
            throw alreadyAssigned(student, course);
        }

        // 1) Descontar un lugar (atómico y condicionado a que quede cupo).
        if (!courses.decrementAvailableSeats(course.id())) {
            throw courseFull(course);
        }

        // 2) Registrar la asignación con la fecha actual. Si falla, el rollback devuelve el lugar.
        try {
            return enrollments.save(new Enrollment(
                    null,
                    Instant.now(clock),
                    student.id(),
                    course.id(),
                    EnrollmentStatus.ACTIVA));
        } catch (DataIntegrityViolationException ex) {
            if (ConstraintViolations.isViolationOf(ex, "uq_enrollment_student_course")) {
                throw alreadyAssigned(student, course);
            }
            if (ConstraintViolations.isViolationOf(ex, "ck_course_cupo_disponible")) {
                throw courseFull(course);
            }
            throw ex;
        }
    }

    private static BusinessRuleViolationException alreadyAssigned(Student student, Course course) {
        return new BusinessRuleViolationException(
                ErrorCode.COURSE_ALREADY_ASSIGNED,
                "El estudiante %d ya tiene asignado el curso %d.".formatted(student.id(), course.id()));
    }

    private static BusinessRuleViolationException courseFull(Course course) {
        return new BusinessRuleViolationException(
                ErrorCode.COURSE_FULL,
                "El curso '%s' no tiene cupo disponible.".formatted(course.codigo()));
    }
}
