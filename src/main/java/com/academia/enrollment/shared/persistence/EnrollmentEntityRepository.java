package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.EnrollmentStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio Spring Data de {@link EnrollmentEntity}. Uso interno del adaptador {@link JpaEnrollmentRepository}.
 */
interface EnrollmentEntityRepository extends JpaRepository<EnrollmentEntity, Long> {

    boolean existsByEstudianteIdAndCursoIdAndEstado(Long estudianteId, Long cursoId, EnrollmentStatus estado);

    List<EnrollmentEntity> findByEstudianteIdAndEstadoOrderByIdAsc(Long estudianteId, EnrollmentStatus estado);
}
