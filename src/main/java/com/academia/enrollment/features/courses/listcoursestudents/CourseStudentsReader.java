package com.academia.enrollment.features.courses.listcoursestudents;

import com.academia.enrollment.shared.domain.EnrollmentStatus;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Consulta de lectura propia de este slice (VSA: cada caso de uso puede tener su propio acceso a datos).
 *
 * <p>La consulta es 100% parametrizada: el código del curso y las fechas nunca se concatenan al
 * texto JPQL, se envían como parámetros vinculados ({@code :cursoId}, {@code :desde}, {@code :hasta},
 * {@code :estado}) que Hibernate traduce a {@code ?} en un {@code PreparedStatement}.
 */
@Component
class CourseStudentsReader {

    private static final String QUERY = """
            select new com.academia.enrollment.features.courses.listcoursestudents.CourseStudent(
                       e.id, e.fecha, e.estado, s.id, s.carne, s.nombre, s.apellido, s.correo)
              from EnrollmentEntity e
              join StudentEntity s on s.id = e.estudianteId
             where e.cursoId = :cursoId
               and e.estado = :estado
               and e.fecha >= :desde
               and e.fecha <  :hasta
             order by e.fecha asc, e.id asc
            """;

    private final EntityManager entityManager;

    CourseStudentsReader(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * @param desde inicio del intervalo, inclusive
     * @param hasta fin del intervalo, exclusivo
     */
    List<CourseStudent> findActiveByCourseAndDateRange(Long cursoId, Instant desde, Instant hasta) {
        return entityManager.createQuery(QUERY, CourseStudent.class)
                .setParameter("cursoId", cursoId)
                .setParameter("estado", EnrollmentStatus.ACTIVA)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }
}
