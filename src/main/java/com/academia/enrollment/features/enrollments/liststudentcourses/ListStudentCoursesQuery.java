package com.academia.enrollment.features.enrollments.liststudentcourses;

/**
 * Query: entrada del caso de uso. No depende de tipos HTTP.
 *
 * @param estudianteId id del estudiante cuyos cursos se consultan
 */
public record ListStudentCoursesQuery(Long estudianteId) {
}
