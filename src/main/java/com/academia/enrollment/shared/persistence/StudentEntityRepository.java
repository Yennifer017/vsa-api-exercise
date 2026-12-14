package com.academia.enrollment.shared.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio Spring Data de {@link StudentEntity}. Uso interno del adaptador {@link JpaStudentRepository}.
 */
interface StudentEntityRepository extends JpaRepository<StudentEntity, Long> {

    boolean existsByCarneIgnoreCase(String carne);
}
