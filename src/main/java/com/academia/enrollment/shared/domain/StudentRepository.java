package com.academia.enrollment.shared.domain;

import java.util.Optional;

/**
 * Puerto de persistencia de estudiantes.
 */
public interface StudentRepository {

    /**
     * Guarda el estudiante; si no tiene id, le asigna uno nuevo.
     *
     * @throws org.springframework.dao.DataIntegrityViolationException si viola una restricción
     *         (por ejemplo, el carné ya existe)
     */
    Student save(Student student);

    Optional<Student> findById(Long id);

    /** Comparación sin distinguir mayúsculas/minúsculas. */
    boolean existsByCarne(String carne);
}
