package com.academia.enrollment.features.courses.listcoursestudents;

import com.academia.enrollment.shared.domain.EnrollmentStatus;
import java.time.Instant;

/**
 * Resultado del caso de uso: un estudiante asignado al curso junto con los datos de su asignación.
 * Se construye directamente desde la consulta JPQL (expresión {@code select new ...}).
 */
public record CourseStudent(
        Long asignacionId,
        Instant fecha,
        EnrollmentStatus estado,
        Long estudianteId,
        String carne,
        String nombre,
        String apellido,
        String correo) {
}
