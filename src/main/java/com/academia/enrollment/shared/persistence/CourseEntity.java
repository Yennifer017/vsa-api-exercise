package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Course;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA de la tabla {@code course} (esquema definido por Flyway en V1).
 * Los casos de uso no la ven: trabajan con el record de dominio {@link Course}.
 */
@Entity
@Table(name = "course")
public class CourseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo", nullable = false, length = 20)
    private String codigo;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Column(name = "cupo", nullable = false)
    private int cupo;

    @Column(name = "cupo_disponible", nullable = false)
    private int cupoDisponible;

    protected CourseEntity() {
        // requerido por JPA
    }

    static CourseEntity from(Course course) {
        CourseEntity entity = new CourseEntity();
        entity.id = course.id();
        entity.codigo = course.codigo();
        entity.nombre = course.nombre();
        entity.descripcion = course.descripcion();
        entity.cupo = course.cupo();
        entity.cupoDisponible = course.cupoDisponible();
        return entity;
    }

    public Course toDomain() {
        return new Course(id, codigo, nombre, descripcion, cupo, cupoDisponible);
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getCupo() {
        return cupo;
    }

    public int getCupoDisponible() {
        return cupoDisponible;
    }
}
