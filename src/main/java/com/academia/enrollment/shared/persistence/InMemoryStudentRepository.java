package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Student;
import com.academia.enrollment.shared.domain.StudentRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/**
 * Adaptador de persistencia en memoria. Los datos se pierden al detener la aplicación.
 */
@Repository
public class InMemoryStudentRepository implements StudentRepository {

    private final AtomicLong sequence = new AtomicLong();
    private final Map<Long, Student> store = new ConcurrentHashMap<>();

    @Override
    public Student save(Student student) {
        long id = student.id() != null ? student.id() : sequence.incrementAndGet();
        Student saved = student.withId(id);
        store.put(id, saved);
        return saved;
    }

    @Override
    public Optional<Student> findById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public boolean existsByCarne(String carne) {
        return store.values().stream().anyMatch(student -> student.carne().equalsIgnoreCase(carne));
    }
}
