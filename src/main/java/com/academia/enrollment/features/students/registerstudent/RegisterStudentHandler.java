package com.academia.enrollment.features.students.registerstudent;

import com.academia.enrollment.shared.domain.Student;
import com.academia.enrollment.shared.domain.StudentRepository;
import com.academia.enrollment.shared.error.BusinessRuleViolationException;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.util.TextNormalizer;
import org.springframework.stereotype.Service;

/**
 * Caso de uso: registrar un estudiante.
 * Regla: el carné es único (sin distinguir mayúsculas ni espacios en los extremos).
 */
@Service
public class RegisterStudentHandler {

    private final StudentRepository students;

    public RegisterStudentHandler(StudentRepository students) {
        this.students = students;
    }

    /**
     * Sincronizado para que la verificación de unicidad y el guardado sean atómicos
     * con el almacenamiento en memoria. Con una base de datos real esto lo garantiza
     * una restricción UNIQUE.
     */
    public synchronized Student handle(RegisterStudentCommand command) {
        String carne = TextNormalizer.strip(command.carne());

        if (students.existsByCarne(carne)) {
            throw new BusinessRuleViolationException(
                    ErrorCode.DUPLICATE_STUDENT_CARNE,
                    "Ya existe un estudiante con el carné '%s'.".formatted(carne));
        }

        return students.save(new Student(
                null,
                carne,
                TextNormalizer.strip(command.nombre()),
                TextNormalizer.blankToNull(command.apellido()),
                TextNormalizer.strip(command.correo())));
    }
}
