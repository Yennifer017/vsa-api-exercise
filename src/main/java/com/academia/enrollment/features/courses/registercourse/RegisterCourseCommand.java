package com.academia.enrollment.features.courses.registercourse;

/**
 * Command: entrada del caso de uso. No depende de tipos HTTP.
 */
public record RegisterCourseCommand(String codigo, String nombre, String descripcion, int cupo) {
}
