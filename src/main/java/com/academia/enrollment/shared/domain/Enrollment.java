package com.academia.enrollment.shared.domain;

import java.time.Instant;

/**
 * Asignación de un curso a un estudiante.
 *
 * @param id           identificador interno único (null antes de persistir)
 * @param fecha        fecha y hora (UTC) en que se realizó la asignación
 * @param estudianteId id del estudiante
 * @param cursoId      id del curso
 * @param estado       estado de la asignación
 */
public record Enrollment(Long id, Instant fecha, Long estudianteId, Long cursoId, EnrollmentStatus estado) {

    public Enrollment withId(Long newId) {
        return new Enrollment(newId, fecha, estudianteId, cursoId, estado);
    }

    public boolean isActive() {
        return estado == EnrollmentStatus.ACTIVA;
    }
}
