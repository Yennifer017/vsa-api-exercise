package com.academia.enrollment.features.courses.registercourse;

import com.academia.enrollment.shared.domain.Course;

/**
 * Response: cuerpo HTTP devuelto por {@code POST /api/courses}.
 */
public record RegisterCourseResponse(Long id, String codigo, String nombre, String descripcion, int cupo) {

    static RegisterCourseResponse from(Course course) {
        return new RegisterCourseResponse(
                course.id(), course.codigo(), course.nombre(), course.descripcion(), course.cupo());
    }
}
