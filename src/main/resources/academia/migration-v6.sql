-- Unifica las dos variantes existentes de la version 5.
-- Database comprueba si cada columna existe antes de ejecutar su ALTER.
ALTER TABLE matriculas ADD COLUMN horario_id INTEGER REFERENCES horarios(id);
CREATE INDEX IF NOT EXISTS ix_matriculas_horario ON matriculas(horario_id);
ALTER TABLE horarios ADD COLUMN clase_id TEXT;
ALTER TABLE horarios ADD COLUMN sala TEXT;
CREATE INDEX IF NOT EXISTS idx_horarios_clase ON horarios(clase_id);
