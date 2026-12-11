package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Enrollment;
import com.academia.enrollment.shared.domain.EnrollmentRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/**
 * Adaptador de persistencia en memoria. Los datos se pierden al detener la aplicación.
 */
@Repository
public class InMemoryEnrollmentRepository implements EnrollmentRepository {

    private final AtomicLong sequence = new AtomicLong();
    private final Map<Long, Enrollment> store = new ConcurrentHashMap<>();

    @Override
    public Enrollment save(Enrollment enrollment) {
        long id = enrollment.id() != null ? enrollment.id() : sequence.incrementAndGet();
        Enrollment saved = enrollment.withId(id);
        store.put(id, saved);
        return saved;
    }

    @Override
    public boolean existsActiveByStudentAndCourse(Long estudianteId, Long cursoId) {
        return store.values().stream()
                .anyMatch(e -> e.isActive()
                        && e.estudianteId().equals(estudianteId)
                        && e.cursoId().equals(cursoId));
    }

    @Override
    public long countActiveByCourse(Long cursoId) {
        return store.values().stream()
                .filter(e -> e.isActive() && e.cursoId().equals(cursoId))
                .count();
    }

    @Override
    public List<Enrollment> findActiveByStudent(Long estudianteId) {
        return store.values().stream()
                .filter(e -> e.isActive() && e.estudianteId().equals(estudianteId))
                .sorted(Comparator.comparing(Enrollment::id))
                .toList();
    }
}
