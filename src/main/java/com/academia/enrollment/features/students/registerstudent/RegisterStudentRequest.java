package com.academia.enrollment.features.students.registerstudent;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request: cuerpo HTTP de {@code POST /api/students}.
 */
public record RegisterStudentRequest(

        @NotBlank(message = "es obligatorio")
        @Size(max = 30, message = "no debe exceder 30 caracteres")
        String carne,

        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "no debe exceder 100 caracteres")
        String nombre,

        @Size(max = 100, message = "no debe exceder 100 caracteres")
        String apellido,

        @NotBlank(message = "es obligatorio")
        @Email(message = "debe ser un correo electrónico válido")
        @Size(max = 150, message = "no debe exceder 150 caracteres")
        String correo) {

    RegisterStudentCommand toCommand() {
        return new RegisterStudentCommand(carne, nombre, apellido, correo);
    }
}
