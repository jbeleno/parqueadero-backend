ALTER TABLE usuario ADD COLUMN IF NOT EXISTS pin_intentos integer;

CREATE INDEX IF NOT EXISTS idx_vehiculo_placa_normalizada
    ON vehiculo (upper(regexp_replace(placa, '[\s.·-]', '', 'g')));
