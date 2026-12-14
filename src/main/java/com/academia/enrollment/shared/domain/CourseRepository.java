package com.academia.enrollment.shared.domain;

import java.util.Optional;

/**
 * Puerto de persistencia de cursos.
 */
public interface CourseRepository {

    Course save(Course course);

    Optional<Course> findById(Long id);

    /** Comparación sin distinguir mayúsculas/minúsculas. */
    Optional<Course> findByCodigo(String codigo);

    /** Comparación sin distinguir mayúsculas/minúsculas. */
    boolean existsByCodigo(String codigo);

    /**
     * Descuenta un lugar disponible de forma atómica, solo si queda al menos uno.
     *
     * @return {@code true} si se descontó; {@code false} si el curso no tenía cupo disponible
     */
    boolean decrementAvailableSeats(Long cursoId);
}
