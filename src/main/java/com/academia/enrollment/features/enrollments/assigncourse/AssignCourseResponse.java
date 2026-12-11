package com.academia.enrollment.features.enrollments.assigncourse;

import com.academia.enrollment.shared.domain.Enrollment;
import com.academia.enrollment.shared.domain.EnrollmentStatus;
import java.time.Instant;

/**
 * Response: cuerpo HTTP devuelto por {@code POST /api/students/{id}/courses}.
 */
public record AssignCourseResponse(
        Long id,
        Instant fecha,
        Long estudianteId,
        Long cursoId,
        EnrollmentStatus estado) {

    static AssignCourseResponse from(Enrollment enrollment) {
        return new AssignCourseResponse(
                enrollment.id(),
                enrollment.fecha(),
                enrollment.estudianteId(),
                enrollment.cursoId(),
                enrollment.estado());
    }
}
