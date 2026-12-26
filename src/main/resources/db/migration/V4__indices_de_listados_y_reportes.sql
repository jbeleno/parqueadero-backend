-- Lo último de un parqueadero y lo de un rango de fechas
CREATE INDEX IF NOT EXISTS idx_ticket_parqueadero_id ON ticket (parqueadero_id, id);
CREATE INDEX IF NOT EXISTS idx_ticket_parqueadero_entrada ON ticket (parqueadero_id, fecha_hora_entrada);
CREATE INDEX IF NOT EXISTS idx_ticket_vehiculo_parqueadero ON ticket (vehiculo_id, parqueadero_id);
CREATE INDEX IF NOT EXISTS idx_factura_parqueadero_id ON factura (parqueadero_id, id);
CREATE INDEX IF NOT EXISTS idx_factura_parqueadero_fecha ON factura (parqueadero_id, fecha_hora);
CREATE INDEX IF NOT EXISTS idx_factura_pendiente ON factura (parqueadero_id) WHERE estado = 'PENDIENTE';
CREATE INDEX IF NOT EXISTS idx_pago_fecha ON pago (fecha_hora);

-- Claves ajenas por las que se busca
CREATE INDEX IF NOT EXISTS idx_usuario_rol_usuario ON usuario_rol (usuario_id);
CREATE INDEX IF NOT EXISTS idx_usuario_persona ON usuario (persona_id);
CREATE INDEX IF NOT EXISTS idx_refresh_token_usuario ON refresh_token (usuario_id);
CREATE INDEX IF NOT EXISTS idx_reserva_vehiculo ON reserva (vehiculo_id);
CREATE INDEX IF NOT EXISTS idx_suscripcion_tarifa ON suscripcion (tarifa_id);
CREATE INDEX IF NOT EXISTS idx_movimiento_saldo_pago ON movimiento_saldo (pago_id);

-- Los que otro índice ya cubre
DROP INDEX IF EXISTS idx_ticket_parqueadero;
DROP INDEX IF EXISTS idx_ticket_vehiculo;
DROP INDEX IF EXISTS idx_factura_parqueadero;
DROP INDEX IF EXISTS idx_usuario_correo;
DROP INDEX IF EXISTS idx_usrparq_parq;
DROP INDEX IF EXISTS idx_cierre_dia_parq;
DROP INDEX IF EXISTS idx_mov_saldo_susc;
DROP INDEX IF EXISTS idx_resol_parq;
DROP INDEX IF EXISTS idx_empresa_config_empresa;
DROP INDEX IF EXISTS idx_validacion_campo_empresa;
DROP INDEX IF EXISTS idx_emp_cat_global_empresa;
