package com.academia.enrollment.shared.domain;

import java.util.List;

/**
 * Puerto de persistencia de asignaciones. Las consultas "Active" solo consideran
 * asignaciones en estado {@link EnrollmentStatus#ACTIVA}.
 */
public interface EnrollmentRepository {

    /**
     * Guarda la asignación; si no tiene id, le asigna uno nuevo.
     *
     * @throws org.springframework.dao.DataIntegrityViolationException si viola una restricción
     *         (por ejemplo, el mismo estudiante y curso ya existen)
     */
    Enrollment save(Enrollment enrollment);

    boolean existsActiveByStudentAndCourse(Long estudianteId, Long cursoId);

    List<Enrollment> findActiveByStudent(Long estudianteId);
}
