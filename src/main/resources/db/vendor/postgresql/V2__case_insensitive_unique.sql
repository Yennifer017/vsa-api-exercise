-- =====================================================================================
-- V2 (PostgreSQL): la regla de negocio exige que carné y código sean únicos SIN distinguir
-- mayúsculas ("mat101" = "MAT101"). Los UNIQUE de V1 son sensibles a mayúsculas, así que se
-- agregan índices únicos sobre LOWER(...). Se conserva el valor tal como lo envió el cliente.
-- =====================================================================================
CREATE UNIQUE INDEX uq_student_carne_lower ON student (LOWER(carne));
CREATE UNIQUE INDEX uq_course_codigo_lower ON course (LOWER(codigo));
