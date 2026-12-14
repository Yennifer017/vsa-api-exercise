package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.CourseRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * Adaptador JPA del puerto {@link CourseRepository} sobre PostgreSQL.
 */
@Repository
public class JpaCourseRepository implements CourseRepository {

    private final CourseEntityRepository jpa;

    public JpaCourseRepository(CourseEntityRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Course save(Course course) {
        return jpa.saveAndFlush(CourseEntity.from(course)).toDomain();
    }

    @Override
    public Optional<Course> findById(Long id) {
        return id == null ? Optional.empty() : jpa.findById(id).map(CourseEntity::toDomain);
    }

    @Override
    public Optional<Course> findByCodigo(String codigo) {
        return jpa.findByCodigoIgnoreCase(codigo).map(CourseEntity::toDomain);
    }

    @Override
    public boolean existsByCodigo(String codigo) {
        return jpa.existsByCodigoIgnoreCase(codigo);
    }

    @Override
    public boolean decrementAvailableSeats(Long cursoId) {
        return jpa.decrementAvailableSeats(cursoId) == 1;
    }
}
