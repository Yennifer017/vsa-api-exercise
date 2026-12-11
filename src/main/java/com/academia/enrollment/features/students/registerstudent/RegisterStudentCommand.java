package com.academia.enrollment.features.students.registerstudent;

/**
 * Command: entrada del caso de uso. No depende de tipos HTTP.
 */
public record RegisterStudentCommand(String carne, String nombre, String apellido, String correo) {
}
