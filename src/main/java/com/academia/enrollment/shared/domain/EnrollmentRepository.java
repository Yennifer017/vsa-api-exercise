package com.academia.enrollment.shared.domain;

import java.util.List;

/**
 * Puerto de persistencia de asignaciones. Las consultas "Active" solo consideran
 * asignaciones en estado {@link EnrollmentStatus#ACTIVA}.
 */
public interface EnrollmentRepository {

    /** Guarda la asignación; si no tiene id, le asigna uno nuevo. */
    Enrollment save(Enrollment enrollment);

    boolean existsActiveByStudentAndCourse(Long estudianteId, Long cursoId);

    long countActiveByCourse(Long cursoId);

    /** Asignaciones activas del estudiante, en orden de creación. */
    List<Enrollment> findActiveByStudent(Long estudianteId);
}
