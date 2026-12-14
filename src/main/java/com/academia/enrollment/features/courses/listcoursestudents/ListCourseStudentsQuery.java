package com.academia.enrollment.features.courses.listcoursestudents;

import java.time.LocalDate;

/**
 * Query: entrada del caso de uso. No depende de tipos HTTP.
 *
 * @param codigoCurso código del curso (sin distinguir mayúsculas)
 * @param desde       primer día del rango, inclusive (UTC)
 * @param hasta       último día del rango, inclusive (UTC)
 */
public record ListCourseStudentsQuery(String codigoCurso, LocalDate desde, LocalDate hasta) {
}
