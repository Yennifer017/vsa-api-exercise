package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Course;
import com.academia.enrollment.shared.domain.CourseRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/**
 * Adaptador de persistencia en memoria. Los datos se pierden al detener la aplicación.
 */
@Repository
public class InMemoryCourseRepository implements CourseRepository {

    private final AtomicLong sequence = new AtomicLong();
    private final Map<Long, Course> store = new ConcurrentHashMap<>();

    @Override
    public Course save(Course course) {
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
    public boolean existsByCodigo(String codigo) {
        return store.values().stream().anyMatch(course -> course.codigo().equalsIgnoreCase(codigo));
    }
}
