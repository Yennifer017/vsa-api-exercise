package com.academia.enrollment.features.courses.registercourse;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Request: cuerpo HTTP de {@code POST /api/courses}.
 */
public record RegisterCourseRequest(

        @NotBlank(message = "es obligatorio")
        @Size(max = 20, message = "no debe exceder 20 caracteres")
        String codigo,

        @NotBlank(message = "es obligatorio")
        @Size(max = 150, message = "no debe exceder 150 caracteres")
        String nombre,

        @Size(max = 500, message = "no debe exceder 500 caracteres")
        String descripcion,

        @NotNull(message = "es obligatorio")
        @Positive(message = "debe ser mayor que cero")
        Integer cupo) {

    RegisterCourseCommand toCommand() {
        return new RegisterCourseCommand(codigo, nombre, descripcion, cupo);
    }
}
