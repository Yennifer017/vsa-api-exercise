package com.academia.enrollment.shared.domain;

/**
 * Curso ofrecido por la unidad académica.
 *
 * @param id          identificador interno único (null antes de persistir)
 * @param codigo      código del curso, único (sin distinguir mayúsculas)
 * @param nombre      nombre del curso
 * @param descripcion descripción, opcional
 * @param cupo        número máximo de estudiantes con asignación activa (mayor que cero)
 */
public record Course(Long id, String codigo, String nombre, String descripcion, int cupo) {

    public Course withId(Long newId) {
        return new Course(newId, codigo, nombre, descripcion, cupo);
    }
}
