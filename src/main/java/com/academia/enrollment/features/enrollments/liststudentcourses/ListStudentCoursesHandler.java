package com.academia.enrollment.features.enrollments.liststudentcourses;

import com.academia.enrollment.shared.domain.CourseRepository;
import com.academia.enrollment.shared.domain.EnrollmentRepository;
import com.academia.enrollment.shared.domain.StudentRepository;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.error.ResourceNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso: listar los cursos activos de un estudiante.
 * Regla: el estudiante debe existir.
 */
@Service
@Transactional(readOnly = true)
public class ListStudentCoursesHandler {

    private final StudentRepository students;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;

    public ListStudentCoursesHandler(
            StudentRepository students,
            CourseRepository courses,
            EnrollmentRepository enrollments) {
        this.students = students;
        this.courses = courses;
        this.enrollments = enrollments;
    }

    public List<StudentCourse> handle(ListStudentCoursesQuery query) {
        students.findById(query.estudianteId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.STUDENT_NOT_FOUND,
                        "No existe un estudiante con id %d.".formatted(query.estudianteId())));

        return enrollments.findActiveByStudent(query.estudianteId()).stream()
                .map(enrollment -> new StudentCourse(
                        enrollment,
                        courses.findById(enrollment.cursoId())
                                .orElseThrow(() -> new IllegalStateException(
                                        "La asignación %d referencia un curso inexistente (%d)."
                                                .formatted(enrollment.id(), enrollment.cursoId())))))
                .toList();
    }
}
