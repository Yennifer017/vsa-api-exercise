package com.academia.enrollment.features.courses.registercourse;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.CourseRepository;
import com.academia.enrollment.shared.error.BusinessRuleViolationException;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.util.TextNormalizer;
import org.springframework.stereotype.Service;

/**
 * Caso de uso: registrar un curso.
 * Reglas: el código es único (sin distinguir mayúsculas ni espacios en los extremos);
 * el cupo mayor que cero se valida en el borde con Bean Validation (ver {@link RegisterCourseRequest}).
 */
@Service
public class RegisterCourseHandler {

    private final CourseRepository courses;

    public RegisterCourseHandler(CourseRepository courses) {
        this.courses = courses;
    }

    /**
     * Sincronizado para que la verificación de unicidad y el guardado sean atómicos
     * con el almacenamiento en memoria. Con una base de datos real esto lo garantiza
     * una restricción UNIQUE.
     */
    public synchronized Course handle(RegisterCourseCommand command) {
        String codigo = TextNormalizer.strip(command.codigo());

        if (courses.existsByCodigo(codigo)) {
            throw new BusinessRuleViolationException(
                    ErrorCode.DUPLICATE_COURSE_CODE,
                    "Ya existe un curso con el código '%s'.".formatted(codigo));
        }

        return courses.save(new Course(
                null,
                codigo,
                TextNormalizer.strip(command.nombre()),
                TextNormalizer.blankToNull(command.descripcion()),
                command.cupo()));
    }
}
