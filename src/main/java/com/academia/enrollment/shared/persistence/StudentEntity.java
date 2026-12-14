package com.academia.enrollment.shared.persistence;

import com.academia.enrollment.shared.domain.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA de la tabla {@code student} (esquema definido por Flyway en V1).
 * Los casos de uso no la ven: trabajan con el record de dominio {@link Student}.
 */
@Entity
@Table(name = "student")
public class StudentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "carne", nullable = false, length = 30)
    private String carne;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellido", length = 100)
    private String apellido;

    @Column(name = "correo", nullable = false, length = 150)
    private String correo;

    protected StudentEntity() {
        // requerido por JPA
    }

    static StudentEntity from(Student student) {
        StudentEntity entity = new StudentEntity();
        entity.id = student.id();
        entity.carne = student.carne();
        entity.nombre = student.nombre();
        entity.apellido = student.apellido();
        entity.correo = student.correo();
        return entity;
    }

    public Student toDomain() {
        return new Student(id, carne, nombre, apellido, correo);
    }

    public Long getId() {
        return id;
    }

    public String getCarne() {
        return carne;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public String getCorreo() {
        return correo;
    }
}
