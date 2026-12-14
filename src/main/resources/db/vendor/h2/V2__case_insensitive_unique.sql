-- =====================================================================================
-- V2 (H2, solo pruebas sin Docker): equivalente de los índices únicos sobre LOWER(...) de
-- PostgreSQL. H2 no admite índices sobre expresiones, así que se usa una columna calculada.
-- =====================================================================================
ALTER TABLE student ADD COLUMN carne_lower VARCHAR(30) GENERATED ALWAYS AS (LOWER(carne));
ALTER TABLE student ADD CONSTRAINT uq_student_carne_lower UNIQUE (carne_lower);

ALTER TABLE course ADD COLUMN codigo_lower VARCHAR(20) GENERATED ALWAYS AS (LOWER(codigo));
ALTER TABLE course ADD CONSTRAINT uq_course_codigo_lower UNIQUE (codigo_lower);
