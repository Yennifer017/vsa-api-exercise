package com.academia.enrollment.features.courses.listcoursestudents;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.CourseRepository;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.error.InvalidRequestException;
import com.academia.enrollment.shared.error.ResourceNotFoundException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso: listar los estudiantes asignados (asignación {@code ACTIVA}) a un curso cuya fecha de
 * asignación está dentro de un rango de días.
 *
 * <p>Reglas:
 * <ul>
 *   <li>{@code desde} no puede ser posterior a {@code hasta}.</li>
 *   <li>El curso debe existir (se busca por código, sin distinguir mayúsculas).</li>
 *   <li>El rango incluye ambos días completos en UTC: {@code [desde 00:00, hasta+1 00:00)}.</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class ListCourseStudentsHandler {

    private final CourseRepository courses;
    private final CourseStudentsReader reader;

    ListCourseStudentsHandler(CourseRepository courses, CourseStudentsReader reader) {
        this.courses = courses;
        this.reader = reader;
    }

    public List<CourseStudent> handle(ListCourseStudentsQuery query) {
        if (query.desde().isAfter(query.hasta())) {
            throw new InvalidRequestException(
                    ErrorCode.INVALID_DATE_RANGE,
                    "La fecha 'from' (%s) no puede ser posterior a 'to' (%s).".formatted(query.desde(), query.hasta()));
        }

        String codigo = query.codigoCurso().strip();
        Course course = courses.findByCodigo(codigo)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.COURSE_NOT_FOUND,
                        "No existe un curso con el código '%s'.".formatted(codigo)));

        Instant desde = query.desde().atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant hastaExclusivo = query.hasta().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        return reader.findActiveByCourseAndDateRange(course.id(), desde, hastaExclusivo);
    }
}
