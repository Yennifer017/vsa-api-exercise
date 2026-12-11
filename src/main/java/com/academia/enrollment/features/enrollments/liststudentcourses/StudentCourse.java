package com.academia.enrollment.features.enrollments.liststudentcourses;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.Enrollment;

/**
 * Resultado del caso de uso: una asignación junto con los datos del curso asignado.
 */
public record StudentCourse(Enrollment enrollment, Course course) {
}
