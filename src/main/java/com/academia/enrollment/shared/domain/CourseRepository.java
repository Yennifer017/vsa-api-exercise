package com.academia.enrollment.shared.domain;

import java.util.Optional;

/**
 * Puerto de persistencia de cursos.
 */
public interface CourseRepository {

    /** Guarda el curso; si no tiene id, le asigna uno nuevo. */
    Course save(Course course);

    Optional<Course> findById(Long id);

    /** Comparación sin distinguir mayúsculas/minúsculas. */
    boolean existsByCodigo(String codigo);
}
