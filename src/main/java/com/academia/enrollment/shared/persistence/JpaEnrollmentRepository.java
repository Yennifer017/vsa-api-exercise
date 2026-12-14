package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Enrollment;
import com.academia.enrollment.shared.domain.EnrollmentRepository;
import com.academia.enrollment.shared.domain.EnrollmentStatus;
import java.util.List;
import org.springframework.stereotype.Repository;

/**
 * Adaptador JPA del puerto {@link EnrollmentRepository} sobre PostgreSQL.
 */
@Repository
public class JpaEnrollmentRepository implements EnrollmentRepository {

    private final EnrollmentEntityRepository jpa;

    public JpaEnrollmentRepository(EnrollmentEntityRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Enrollment save(Enrollment enrollment) {
        return jpa.saveAndFlush(EnrollmentEntity.from(enrollment)).toDomain();
    }

    @Override
    public boolean existsActiveByStudentAndCourse(Long estudianteId, Long cursoId) {
        return jpa.existsByEstudianteIdAndCursoIdAndEstado(estudianteId, cursoId, EnrollmentStatus.ACTIVA);
    }

    @Override
    public List<Enrollment> findActiveByStudent(Long estudianteId) {
        return jpa.findByEstudianteIdAndEstadoOrderByIdAsc(estudianteId, EnrollmentStatus.ACTIVA).stream()
                .map(EnrollmentEntity::toDomain)
                .toList();
    }
}
