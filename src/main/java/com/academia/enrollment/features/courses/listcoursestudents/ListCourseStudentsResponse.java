package com.academia.enrollment.features.courses.listcoursestudents;

import com.academia.enrollment.shared.domain.EnrollmentStatus;
import java.time.Instant;

/**
 * Response: elemento de la lista devuelta por {@code GET /api/courses/{code}/students}.
 *
 * @param asignacionId id de la asignación
 * @param fecha        fecha y hora (UTC) de la asignación
 * @param estado       estado de la asignación
 * @param estudiante   datos del estudiante asignado
 */
public record ListCourseStudentsResponse(
        Long asignacionId,
        Instant fecha,
        EnrollmentStatus estado,
        StudentInfo estudiante) {

    public record StudentInfo(Long id, String carne, String nombre, String apellido, String correo) {
    }

    static ListCourseStudentsResponse from(CourseStudent row) {
        return new ListCourseStudentsResponse(
                row.asignacionId(),
                row.fecha(),
                row.estado(),
                new StudentInfo(row.estudianteId(), row.carne(), row.nombre(), row.apellido(), row.correo()));
    }
}
