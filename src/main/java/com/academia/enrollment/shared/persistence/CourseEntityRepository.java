package com.academia.enrollment.shared.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Repositorio Spring Data de {@link CourseEntity}. Uso interno del adaptador {@link JpaCourseRepository}.
 */
interface CourseEntityRepository extends JpaRepository<CourseEntity, Long> {

    Optional<CourseEntity> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);

    /**
     * Descuenta un lugar en una sola sentencia {@code UPDATE ... WHERE cupo_disponible > 0}.
     * La base de datos bloquea la fila durante la actualización, así que dos transacciones
     * concurrentes no pueden tomar el mismo último lugar. Se une a la transacción del caso de uso.
     *
     * @return filas actualizadas: 1 si se descontó, 0 si no había cupo
     */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CourseEntity c
               set c.cupoDisponible = c.cupoDisponible - 1
             where c.id = :cursoId
               and c.cupoDisponible > 0
            """)
    int decrementAvailableSeats(@Param("cursoId") Long cursoId);
}
