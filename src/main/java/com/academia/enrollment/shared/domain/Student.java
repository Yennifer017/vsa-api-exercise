package com.academia.enrollment.shared.domain;

/**
 * Estudiante de la unidad académica.
 *
 * @param id       identificador interno único (null antes de persistir)
 * @param carne    carné institucional, único (sin distinguir mayúsculas)
 * @param nombre   nombre(s)
 * @param apellido apellido(s), opcional
 * @param correo   correo electrónico
 */
public record Student(Long id, String carne, String nombre, String apellido, String correo) {

    public Student withId(Long newId) {
        return new Student(newId, carne, nombre, apellido, correo);
    }
}
