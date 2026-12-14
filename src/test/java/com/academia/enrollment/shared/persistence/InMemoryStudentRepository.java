package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Student;
import com.academia.enrollment.shared.domain.StudentRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Doble de prueba en memoria del puerto (sin Spring ni base de datos) para las pruebas unitarias
 * de los casos de uso. Imita la restricción {@code uq_student_carne} de la base de datos.
 */
public class InMemoryStudentRepository implements StudentRepository {

    private final AtomicLong sequence = new AtomicLong();
    private final Map<Long, Student> store = new ConcurrentHashMap<>();

    @Override
    public synchronized Student save(Student student) {
        boolean duplicate = store.values().stream()
                .anyMatch(s -> !s.id().equals(student.id()) && s.carne().equalsIgnoreCase(student.carne()));
        if (duplicate) {
            throw new DataIntegrityViolationException("uq_student_carne");
        }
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
