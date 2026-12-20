package com.academia.enrollment.shared.security;

/**
 * Catálogo de permisos. Viajan tal cual en el claim {@code permissions} del JWT y se exigen con
 * {@code hasAuthority(...)} en {@link SecurityConfig}. Se autoriza por permiso, nunca por rol.
 */
public final class Permissions {

    public static final String STUDENTS_WRITE = "students:write";
    public static final String COURSES_WRITE = "courses:write";
    public static final String COURSES_READ = "courses:read";
    public static final String ENROLLMENTS_WRITE = "enrollments:write";
    public static final String ENROLLMENTS_READ = "enrollments:read";

    private Permissions() {
    }
}
