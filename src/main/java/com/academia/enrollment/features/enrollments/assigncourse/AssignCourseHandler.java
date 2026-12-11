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
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

/**
 * Caso de uso: asignar un curso a un estudiante.
 *
 * <p>Aplica, en este orden, las reglas de negocio:
 * <ol>
 *   <li>El estudiante existe.</li>
 *   <li>El curso existe.</li>
 *   <li>El curso no está repetido (el estudiante no lo tiene asignado y activo).</li>
 *   <li>Hay cupo disponible (asignaciones activas del curso &lt; cupo).</li>
 * </ol>
 * No depende de tipos HTTP: recibe un {@link AssignCourseCommand} y lanza excepciones de aplicación.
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

    /**
     * Sincronizado para que la verificación de cupo y el guardado sean atómicos con el
     * almacenamiento en memoria (evita sobrepasar el cupo bajo concurrencia). Con una base
     * de datos real se resolvería con una transacción y bloqueo/restricciones.
     */
    public synchronized Enrollment handle(AssignCourseCommand command) {
        Student student = students.findById(command.estudianteId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.STUDENT_NOT_FOUND,
                        "No existe un estudiante con id %d.".formatted(command.estudianteId())));

        Course course = courses.findById(command.cursoId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.COURSE_NOT_FOUND,
                        "No existe un curso con id %d.".formatted(command.cursoId())));

        if (enrollments.existsActiveByStudentAndCourse(student.id(), course.id())) {
            throw new BusinessRuleViolationException(
                    ErrorCode.COURSE_ALREADY_ASSIGNED,
                    "El estudiante %d ya tiene asignado el curso %d.".formatted(student.id(), course.id()));
        }

        if (enrollments.countActiveByCourse(course.id()) >= course.cupo()) {
            throw new BusinessRuleViolationException(
                    ErrorCode.COURSE_FULL,
                    "El curso '%s' no tiene cupo disponible.".formatted(course.codigo()));
        }

        return enrollments.save(new Enrollment(
                null,
                Instant.now(clock),
                student.id(),
                course.id(),
                EnrollmentStatus.ACTIVA));
    }
}
