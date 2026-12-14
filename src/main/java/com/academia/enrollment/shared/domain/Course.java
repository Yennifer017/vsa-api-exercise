package com.academia.enrollment.shared.domain;

/**
 * Curso ofrecido por la unidad académica.
 *
 * @param id             identificador interno único (null antes de persistir)
 * @param codigo         código del curso, único (sin distinguir mayúsculas)
 * @param nombre         nombre del curso
 * @param descripcion    descripción, opcional
 * @param cupo           capacidad total del curso (mayor que cero)
 * @param cupoDisponible lugares disponibles; empieza igual a {@code cupo} y se descuenta en cada
 *                       asignación (nunca negativo)
 */
public record Course(Long id, String codigo, String nombre, String descripcion, int cupo, int cupoDisponible) {

    /** Curso nuevo: todos sus lugares están disponibles. */
    public Course(Long id, String codigo, String nombre, String descripcion, int cupo) {
        this(id, codigo, nombre, descripcion, cupo, cupo);
    }

    public Course withId(Long newId) {
        return new Course(newId, codigo, nombre, descripcion, cupo, cupoDisponible);
    }
}
