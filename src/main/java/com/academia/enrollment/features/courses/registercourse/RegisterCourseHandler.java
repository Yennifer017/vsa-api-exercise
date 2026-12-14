package com.academia.enrollment.features.courses.registercourse;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.CourseRepository;
import com.academia.enrollment.shared.error.BusinessRuleViolationException;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.persistence.ConstraintViolations;
import com.academia.enrollment.shared.util.TextNormalizer;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso: registrar un curso.
 * Reglas: el código es único (sin distinguir mayúsculas ni espacios en los extremos);
 * el cupo mayor que cero se valida en el borde con Bean Validation (ver {@link RegisterCourseRequest})
 * y también con {@code CHECK (cupo > 0)} en la base de datos. Un curso nuevo empieza con todos
 * sus lugares disponibles ({@code cupoDisponible = cupo}).
 *
 * <p>La unicidad la garantiza la base de datos ({@code uq_course_codigo} y
 * {@code uq_course_codigo_lower}); la verificación previa solo da un error claro en el caso común.
 */
@Service
public class RegisterCourseHandler {

    private final CourseRepository courses;

    public RegisterCourseHandler(CourseRepository courses) {
        this.courses = courses;
    }

    @Transactional
    public Course handle(RegisterCourseCommand command) {
        String codigo = TextNormalizer.strip(command.codigo());

        if (courses.existsByCodigo(codigo)) {
            throw duplicateCode(codigo);
        }

        try {
            return courses.save(new Course(
                    null,
                    codigo,
                    TextNormalizer.strip(command.nombre()),
                    TextNormalizer.blankToNull(command.descripcion()),
                    command.cupo()));
        } catch (DataIntegrityViolationException ex) {
            if (ConstraintViolations.isViolationOf(ex, "uq_course_codigo")) {
                throw duplicateCode(codigo);
            }
            throw ex;
        }
    }

    private static BusinessRuleViolationException duplicateCode(String codigo) {
        return new BusinessRuleViolationException(
                ErrorCode.DUPLICATE_COURSE_CODE,
                "Ya existe un curso con el código '%s'.".formatted(codigo));
    }
}
