package com.academia.enrollment.shared.domain;

/**
 * Estado de una asignación estudiante-curso.
 * Solo las asignaciones {@link #ACTIVA} ocupan cupo y cuentan como curso repetido.
 */
public enum EnrollmentStatus {
    ACTIVA,
    CANCELADA
}
