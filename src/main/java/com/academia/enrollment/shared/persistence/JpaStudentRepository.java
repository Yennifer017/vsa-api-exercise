package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Student;
import com.academia.enrollment.shared.domain.StudentRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * Adaptador JPA del puerto {@link StudentRepository} sobre PostgreSQL.
 */
@Repository
public class JpaStudentRepository implements StudentRepository {

    private final StudentEntityRepository jpa;

    public JpaStudentRepository(StudentEntityRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Student save(Student student) {
        // saveAndFlush: el INSERT se ejecuta ya, y una violación de UNIQUE se lanza aquí mismo.
        return jpa.saveAndFlush(StudentEntity.from(student)).toDomain();
    }

    @Override
    public Optional<Student> findById(Long id) {
        return id == null ? Optional.empty() : jpa.findById(id).map(StudentEntity::toDomain);
    }

    @Override
    public boolean existsByCarne(String carne) {
        return jpa.existsByCarneIgnoreCase(carne);
    }
}
