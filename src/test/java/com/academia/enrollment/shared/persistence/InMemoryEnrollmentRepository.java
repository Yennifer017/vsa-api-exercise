package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Enrollment;
import com.academia.enrollment.shared.domain.EnrollmentRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Doble de prueba en memoria del puerto (sin Spring ni base de datos) para las pruebas unitarias
 * de los casos de uso. Imita {@code uq_enrollment_student_course}: un mismo estudiante y curso
 * solo pueden aparecer una vez, sin importar el estado.
 */
public class InMemoryEnrollmentRepository implements EnrollmentRepository {

    private final AtomicLong sequence = new AtomicLong();
    private final Map<Long, Enrollment> store = new ConcurrentHashMap<>();

    @Override
    public synchronized Enrollment save(Enrollment enrollment) {
        boolean duplicate = store.values().stream()
                .anyMatch(e -> !e.id().equals(enrollment.id())
                        && e.estudianteId().equals(enrollment.estudianteId())
                        && e.cursoId().equals(enrollment.cursoId()));
        if (duplicate) {
            throw new DataIntegrityViolationException("uq_enrollment_student_course");
        }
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
    public List<Enrollment> findActiveByStudent(Long estudianteId) {
        return store.values().stream()
                .filter(e -> e.isActive() && e.estudianteId().equals(estudianteId))
                .sorted(Comparator.comparing(Enrollment::id))
                .toList();
    }
}
