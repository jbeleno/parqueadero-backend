CREATE INDEX IF NOT EXISTS idx_usuario_correo_mayusculas ON usuario (upper(correo));
