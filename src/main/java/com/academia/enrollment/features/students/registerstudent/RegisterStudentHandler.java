package com.academia.enrollment.features.students.registerstudent;

import com.academia.enrollment.shared.domain.Student;
import com.academia.enrollment.shared.domain.StudentRepository;
import com.academia.enrollment.shared.error.BusinessRuleViolationException;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.persistence.ConstraintViolations;
import com.academia.enrollment.shared.util.TextNormalizer;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso: registrar un estudiante.
 * Regla: el carné es único (sin distinguir mayúsculas ni espacios en los extremos).
 *
 * <p>La unicidad la garantiza la base de datos ({@code uq_student_carne} y
 * {@code uq_student_carne_lower}). La verificación previa solo da un error claro en el caso
 * común; si dos solicitudes con el mismo carné llegan a la vez, la restricción rechaza la
 * segunda y se responde el mismo error.
 */
@Service
public class RegisterStudentHandler {

    private final StudentRepository students;

    public RegisterStudentHandler(StudentRepository students) {
        this.students = students;
    }

    @Transactional
    public Student handle(RegisterStudentCommand command) {
        String carne = TextNormalizer.strip(command.carne());

        if (students.existsByCarne(carne)) {
            throw duplicateCarne(carne);
        }

        try {
            return students.save(new Student(
                    null,
                    carne,
                    TextNormalizer.strip(command.nombre()),
                    TextNormalizer.blankToNull(command.apellido()),
                    TextNormalizer.strip(command.correo())));
        } catch (DataIntegrityViolationException ex) {
            if (ConstraintViolations.isViolationOf(ex, "uq_student_carne")) {
                throw duplicateCarne(carne);
            }
            throw ex;
        }
    }

    private static BusinessRuleViolationException duplicateCarne(String carne) {
        return new BusinessRuleViolationException(
                ErrorCode.DUPLICATE_STUDENT_CARNE,
                "Ya existe un estudiante con el carné '%s'.".formatted(carne));
    }
}
