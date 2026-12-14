package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.CourseRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Doble de prueba en memoria del puerto (sin Spring ni base de datos) para las pruebas unitarias
 * de los casos de uso. Imita {@code uq_course_codigo} y el descuento condicional de cupo.
 */
public class InMemoryCourseRepository implements CourseRepository {

    private final AtomicLong sequence = new AtomicLong();
    private final Map<Long, Course> store = new ConcurrentHashMap<>();

    @Override
    public synchronized Course save(Course course) {
        boolean duplicate = store.values().stream()
                .anyMatch(c -> !c.id().equals(course.id()) && c.codigo().equalsIgnoreCase(course.codigo()));
        if (duplicate) {
            throw new DataIntegrityViolationException("uq_course_codigo");
        }
        long id = course.id() != null ? course.id() : sequence.incrementAndGet();
        Course saved = course.withId(id);
        store.put(id, saved);
        return saved;
    }

    @Override
    public Optional<Course> findById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Course> findByCodigo(String codigo) {
        return store.values().stream().filter(course -> course.codigo().equalsIgnoreCase(codigo)).findFirst();
    }

    @Override
    public boolean existsByCodigo(String codigo) {
        return findByCodigo(codigo).isPresent();
    }

    @Override
    public synchronized boolean decrementAvailableSeats(Long cursoId) {
        Course course = store.get(cursoId);
        if (course == null || course.cupoDisponible() <= 0) {
            return false;
        }
        store.put(cursoId, new Course(course.id(), course.codigo(), course.nombre(), course.descripcion(),
                course.cupo(), course.cupoDisponible() - 1));
        return true;
    }
}
