package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Enrollment;
import com.academia.enrollment.shared.domain.EnrollmentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Entidad JPA de la tabla {@code enrollment} (esquema definido por Flyway en V1).
 * Las referencias a estudiante y curso se guardan como ids (las claves foráneas las garantiza
 * la base de datos), igual que en el record de dominio {@link Enrollment}.
 */
@Entity
@Table(name = "enrollment")
public class EnrollmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha", nullable = false)
    private Instant fecha;

    @Column(name = "estudiante_id", nullable = false)
    private Long estudianteId;

    @Column(name = "curso_id", nullable = false)
    private Long cursoId;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 10)
    private EnrollmentStatus estado;

    protected EnrollmentEntity() {
        // requerido por JPA
    }

    static EnrollmentEntity from(Enrollment enrollment) {
        EnrollmentEntity entity = new EnrollmentEntity();
        entity.id = enrollment.id();
        entity.fecha = enrollment.fecha();
        entity.estudianteId = enrollment.estudianteId();
        entity.cursoId = enrollment.cursoId();
        entity.estado = enrollment.estado();
        return entity;
    }

    public Enrollment toDomain() {
        return new Enrollment(id, fecha, estudianteId, cursoId, estado);
    }

    public Long getId() {
        return id;
    }

    public Instant getFecha() {
        return fecha;
    }

    public Long getEstudianteId() {
        return estudianteId;
    }

    public Long getCursoId() {
        return cursoId;
    }

    public EnrollmentStatus getEstado() {
        return estado;
    }
}
