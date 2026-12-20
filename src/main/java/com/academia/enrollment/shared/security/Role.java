package com.academia.enrollment.shared.security;

import java.util.Set;

/**
 * Rol: agrupa los permisos que recibe un usuario. El rol solo sirve para asignar permisos; las
 * reglas de acceso preguntan por el permiso.
 */
public enum Role {

    /** Todos los permisos. */
    ADMIN(Set.of(
            Permissions.STUDENTS_WRITE,
            Permissions.COURSES_WRITE,
            Permissions.COURSES_READ,
            Permissions.ENROLLMENTS_WRITE,
            Permissions.ENROLLMENTS_READ)),

    /** Inscribe estudiantes y consulta, pero no puede crear cursos. */
    ASSISTANT(Set.of(
            Permissions.STUDENTS_WRITE,
            Permissions.COURSES_READ,
            Permissions.ENROLLMENTS_WRITE,
            Permissions.ENROLLMENTS_READ));

    private final Set<String> permissions;

    Role(Set<String> permissions) {
        this.permissions = permissions;
    }

    public Set<String> permissions() {
        return permissions;
    }
}
