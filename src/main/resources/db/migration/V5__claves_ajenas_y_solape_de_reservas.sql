-- Una fila vieja que no cumpla no para el despliegue: la regla vale para lo nuevo y el aviso queda en el log.
DO $$
DECLARE
    fk record;
    nombre text;
BEGIN
    FOR fk IN SELECT * FROM (VALUES
        ('ticket', 'suscripcion_id', 'suscripcion'),
        ('ticket', 'estado_ticket_id', 'estado_ticket'),
        ('reserva', 'pago_anticipo_id', 'pago'),
        ('reserva', 'canal_origen_id', 'canal_origen_reserva'),
        ('tarifa', 'unidad_id', 'unidad_tarifa'),
        ('vehiculo', 'placa_pais_id', 'pais_codigo_placa'),
        ('vehiculo', 'tipo_servicio_id', 'tipo_servicio_vehiculo'),
        ('dispositivo', 'tipo_acceso_id', 'tipo_acceso_dispositivo'),
        ('persona', 'ciudad_id', 'ciudad'),
        ('persona', 'nacionalidad_pais_id', 'pais'),
        ('persona', 'tipo_documento_id', 'tipo_documento'),
        ('persona', 'genero_id', 'genero'),
        ('persona', 'estado_civil_id', 'estado_civil'),
        ('empresa', 'ciudad_id', 'ciudad'),
        ('empresa', 'moneda_id', 'moneda'),
        ('empresa', 'zona_horaria_id', 'zona_horaria'),
        ('empresa', 'tipo_documento_id', 'tipo_documento'),
        ('empresa', 'regimen_tributario_id', 'regimen_tributario'),
        ('empresa', 'representante_legal_persona_id', 'persona'),
        ('empresa_config', 'empresa_id', 'empresa'),
        ('empresa_validacion_campo', 'empresa_id', 'empresa'),
        ('empresa_catalogo_global_activo', 'empresa_id', 'empresa'),
        ('empresa_metodo_pago', 'empresa_id', 'empresa'),
        ('estado_ticket', 'empresa_id', 'empresa'),
        ('estado_factura', 'empresa_id', 'empresa'),
        ('estado_pago', 'empresa_id', 'empresa'),
        ('estado_suscripcion', 'empresa_id', 'empresa'),
        ('estado_caja', 'empresa_id', 'empresa'),
        ('tipo_movimiento_caja', 'empresa_id', 'empresa'),
        ('tipo_movimiento_saldo', 'empresa_id', 'empresa'),
        ('tipo_descuento_convenio', 'empresa_id', 'empresa'),
        ('tipo_resolucion_dian', 'empresa_id', 'empresa'),
        ('origen_factura', 'empresa_id', 'empresa'),
        ('reporte_definicion', 'empresa_id', 'empresa')
    ) AS v(tabla, columna, destino) LOOP
        nombre := 'fk_' || fk.tabla || '_' || fk.columna;
        EXECUTE format('ALTER TABLE %I ADD CONSTRAINT %I FOREIGN KEY (%I) REFERENCES %I NOT VALID',
                       fk.tabla, nombre, fk.columna, fk.destino);
        BEGIN
            EXECUTE format('ALTER TABLE %I VALIDATE CONSTRAINT %I', fk.tabla, nombre);
        EXCEPTION WHEN foreign_key_violation THEN
            RAISE WARNING 'Hay filas de %.% que apuntan a un % que no existe', fk.tabla, fk.columna, fk.destino;
        END;
    END LOOP;
END $$;

-- Dos reservas viejas que ya se solaparon no se tocan: si las hay, la regla cubre las que terminan de hoy en adelante.
DO $$
DECLARE
    regla text := 'ALTER TABLE reserva ADD CONSTRAINT ex_reserva_punto_sin_solape
        EXCLUDE USING gist (punto_parqueo_id WITH =, tsrange(fecha_hora_inicio, fecha_hora_fin) WITH &&)
        WHERE (punto_parqueo_id IS NOT NULL AND estado IN (''PENDIENTE'', ''CONFIRMADA'')';
BEGIN
    CREATE EXTENSION IF NOT EXISTS btree_gist;
    BEGIN
        EXECUTE regla || ')';
    EXCEPTION WHEN exclusion_violation OR data_exception THEN
        EXECUTE regla || format(' AND fecha_hora_fin > %L::timestamp)', localtimestamp);
    END;
EXCEPTION WHEN exclusion_violation OR data_exception OR insufficient_privilege OR undefined_file OR feature_not_supported THEN
    RAISE WARNING 'La base no impide las reservas solapadas, solo la aplicación: %', SQLERRM;
END $$;

-- Con una fila que no cumpla no se crean: también se comprobarían al archivarla, y no dejarían.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM reserva WHERE fecha_hora_fin <= fecha_hora_inicio) THEN
        RAISE WARNING 'Hay reservas que terminan antes de empezar: la base no lo impide, solo la aplicación';
    ELSE
        ALTER TABLE reserva ADD CONSTRAINT ck_reserva_fin_posterior CHECK (fecha_hora_fin > fecha_hora_inicio);
    END IF;
    IF EXISTS (SELECT 1 FROM tarifa WHERE fecha_fin_vigencia < fecha_inicio_vigencia) THEN
        RAISE WARNING 'Hay tarifas cuya vigencia termina antes de empezar: la base no lo impide, solo la aplicación';
    ELSE
        ALTER TABLE tarifa ADD CONSTRAINT ck_tarifa_vigencia CHECK (fecha_fin_vigencia >= fecha_inicio_vigencia);
    END IF;
END $$;

UPDATE suscripcion SET version = 0 WHERE version IS NULL;
ALTER TABLE suscripcion ALTER COLUMN version SET DEFAULT 0, ALTER COLUMN version SET NOT NULL;
