package com.academia.enrollment.features.enrollments.assigncourse;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Request (REPR): cuerpo HTTP de {@code POST /api/students/{id}/courses}.
 * El id del estudiante viaja en la ruta, no en el cuerpo.
 */
public record AssignCourseRequest(

        @NotNull(message = "es obligatorio")
        @Positive(message = "debe ser mayor que cero")
        Long cursoId) {
}
