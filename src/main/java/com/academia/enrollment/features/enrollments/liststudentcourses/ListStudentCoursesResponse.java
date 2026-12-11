package com.academia.enrollment.features.enrollments.liststudentcourses;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.Enrollment;
import com.academia.enrollment.shared.domain.EnrollmentStatus;
import java.time.Instant;

/**
 * Response: elemento de la lista devuelta por {@code GET /api/students/{id}/courses}.
 *
 * @param asignacionId id de la asignación
 * @param fecha        fecha y hora (UTC) de la asignación
 * @param estado       estado de la asignación
 * @param curso        datos del curso asignado
 */
public record ListStudentCoursesResponse(
        Long asignacionId,
        Instant fecha,
        EnrollmentStatus estado,
        CourseInfo curso) {

    public record CourseInfo(Long id, String codigo, String nombre, String descripcion, int cupo) {
    }

    static ListStudentCoursesResponse from(StudentCourse studentCourse) {
        Enrollment enrollment = studentCourse.enrollment();
        Course course = studentCourse.course();
        return new ListStudentCoursesResponse(
                enrollment.id(),
                enrollment.fecha(),
                enrollment.estado(),
                new CourseInfo(course.id(), course.codigo(), course.nombre(), course.descripcion(), course.cupo()));
    }
}
