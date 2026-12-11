package com.academia.enrollment.features.enrollments.assigncourse;

/**
 * Command: entrada del caso de uso "Asignar curso".
 * Es un objeto plano, sin tipos HTTP ni anotaciones de Spring MVC.
 *
 * @param estudianteId id del estudiante al que se asigna el curso
 * @param cursoId      id del curso a asignar
 */
public record AssignCourseCommand(Long estudianteId, Long cursoId) {
}
