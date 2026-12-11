package com.academia.enrollment.features.students.registerstudent;

import com.academia.enrollment.shared.domain.Student;

/**
 * Response: cuerpo HTTP devuelto por {@code POST /api/students}.
 */
public record RegisterStudentResponse(Long id, String carne, String nombre, String apellido, String correo) {

    static RegisterStudentResponse from(Student student) {
        return new RegisterStudentResponse(
                student.id(), student.carne(), student.nombre(), student.apellido(), student.correo());
    }
}
