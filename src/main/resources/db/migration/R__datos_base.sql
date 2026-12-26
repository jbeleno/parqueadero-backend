-- Datos de partida. Flyway lo repite cuando cambia el fichero; no toca lo que ya existe.

INSERT INTO estado (id, nombre, descripcion, codigo, color_hex, icono, orden_display) VALUES
    (1, 'ACTIVO', 'Registro activo y operativo', 'ACTIVO', '#10b981', 'check-circle', 1),
    (2, 'INACTIVO', 'Registro deshabilitado temporalmente', 'INACTIVO', '#6b7280', 'circle-off', 2),
    (3, 'ARCHIVADO', 'Registro eliminado lógicamente (soft-delete)', 'ARCHIVADO', '#94a3b8', 'archive', 3)
ON CONFLICT (id) DO NOTHING;
SELECT setval('estado_id_seq', (SELECT max(id) FROM estado));

INSERT INTO rol (id, nombre, descripcion, estado_id, codigo, color_hex, icono, orden_display) VALUES
    (1, 'USER', 'Usuario estándar', 1, 'USER', '#3b82f6', 'user', 1),
    (2, 'ADMIN', 'Administrador de parqueadero', 1, 'ADMIN', '#f59e0b', 'shield', 2),
    (3, 'SUPER_ADMIN', 'Super administrador del sistema', 1, 'SUPER_ADMIN', '#dc2626', 'shield-check', 3),
    (4, 'ADMIN_PARQUEADERO', 'Administrador de uno o varios parqueaderos de la empresa', 1, 'ADMIN_PARQUEADERO', '#7c3aed', 'building', 4),
    (5, 'OPERARIO_CAJA', 'Cajero del turno: opera tickets, pagos y caja', 1, 'OPERARIO_CAJA', '#0ea5e9', 'cash-register', 5)
ON CONFLICT (id) DO NOTHING;
SELECT setval('rol_id_seq', (SELECT max(id) FROM rol));

INSERT INTO tipo_vehiculo (id, nombre, descripcion, codigo, color_hex, icono, orden_display) VALUES
    (1, 'Carro', 'Vehículo tipo automóvil', 'CARRO', '#3b82f6', 'car', 1),
    (2, 'Moto', 'Vehículo tipo motocicleta', 'MOTO', '#ef4444', 'motorcycle', 2),
    (3, 'Bicicleta', 'Vehículo tipo bicicleta', 'CAMIONETA', '#f59e0b', 'truck', 3)
ON CONFLICT (id) DO NOTHING;
SELECT setval('tipo_vehiculo_id_seq', (SELECT max(id) FROM tipo_vehiculo));

INSERT INTO tipo_parqueadero (id, nombre, descripcion, estado_id, codigo, color_hex, icono, orden_display) VALUES
    (1, 'Público', 'Parqueadero abierto al público general', 1, 'PUBLICO', '#10b981', 'globe', 1),
    (2, 'Privado', 'Parqueadero de acceso restringido', 1, 'PRIVADO', '#6366f1', 'lock', 2),
    (3, 'Universitario', 'Parqueadero de institución educativa', 1, 'EMPRESA', '#f59e0b', 'briefcase', 3)
ON CONFLICT (id) DO NOTHING;
SELECT setval('tipo_parqueadero_id_seq', (SELECT max(id) FROM tipo_parqueadero));

INSERT INTO tipo_punto_parqueo (id, nombre, descripcion, estado_id, codigo, color_hex, icono, orden_display) VALUES
    (1, 'Placas', 'Punto de parqueo con identificación por placa', 1, 'NORMAL', '#3b82f6', 'square', 1),
    (2, 'administrativo', 'Punto de parqueo administrativo / reservado', 1, 'DISCAPACITADOS', '#0ea5e9', 'accessibility', 2),
    (3, 'discapacitado', 'Punto de parqueo para personas con discapacidad', 1, 'VIP', '#fbbf24', 'star', 3)
ON CONFLICT (id) DO NOTHING;
SELECT setval('tipo_punto_parqueo_id_seq', (SELECT max(id) FROM tipo_punto_parqueo));

INSERT INTO tipo_dispositivo (id, nombre, descripcion, estado_id, codigo, color_hex, icono, orden_display) VALUES
    (1, 'Sensor', 'Sensor de detección de vehículo', 1, 'CAMARA', '#3b82f6', 'video', 1),
    (2, 'Cámara', 'Cámara de vigilancia / ALPR', 1, 'SENSOR', '#10b981', 'radio', 2),
    (3, 'Barrera', 'Barrera de entrada/salida', 1, 'BARRERA', '#ef4444', 'gate', 3)
ON CONFLICT (id) DO NOTHING;
SELECT setval('tipo_dispositivo_id_seq', (SELECT max(id) FROM tipo_dispositivo));

INSERT INTO pais (id, nombre, acronimo, identificador_internacional) VALUES
    (1, 'Colombia', 'CO', '+57')
ON CONFLICT (id) DO NOTHING;
SELECT setval('pais_id_seq', (SELECT max(id) FROM pais));

INSERT INTO departamento (id, pais_id, nombre, identificador_nacional) VALUES
    (1, 1, 'Huila', '41'),
    (2, 1, 'Tolima', '73'),
    (3, 1, 'Caquetá', '18'),
    (4, 1, 'Putumayo', '86'),
    (5, 1, 'Cauca', '19')
ON CONFLICT (id) DO NOTHING;
SELECT setval('departamento_id_seq', (SELECT max(id) FROM departamento));

INSERT INTO empresa (id, nombre, modo_operacion, descripcion, estado_id) VALUES
    (1, 'Público', 'INFORMAL', 'Empresa por defecto para usuarios sin afiliación a una empresa específica. Permite acceso a parqueaderos públicos.', 1)
ON CONFLICT (id) DO NOTHING;
SELECT setval('empresa_id_seq', (SELECT max(id) FROM empresa));

INSERT INTO ciudad (id, departamento_id, nombre, identificador_departamental) VALUES
    (1, 1, 'Neiva', '001'),
    (2, 1, 'Pitalito', '548'),
    (3, 1, 'Garzón', '298'),
    (4, 1, 'La Plata', '396'),
    (5, 1, 'Campoalegre', '130'),
    (6, 2, 'Ibagué', '001'),
    (7, 2, 'Espinal', '226'),
    (8, 3, 'Florencia', '001'),
    (9, 4, 'Mocoa', '001'),
    (10, 5, 'Popayán', '001')
ON CONFLICT (id) DO NOTHING;
SELECT setval('ciudad_id_seq', (SELECT max(id) FROM ciudad));

INSERT INTO nivel_audit_log (codigo, nombre, descripcion, color_hex, severidad, activo) VALUES
    ('INFO',     'Informativo', 'Operaciones normales del sistema',       '#3b82f6', 0, true),
    ('WARN',     'Advertencia', 'Situacion sospechosa pero no critica',    '#f59e0b', 1, true),
    ('CRITICAL', 'Critico',     'Requiere atencion inmediata',             '#dc2626', 2, true),
    ('DEBUG',    'Depuracion',  'Solo para investigacion tecnica',         '#6b7280',-1, true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO accion_auditable (codigo, nombre, descripcion, color_hex, icono, orden_display, activo) VALUES
    ('CREATE',          'Crear',           'Insertar un nuevo registro',          '#10b981', 'plus-circle',  1, true),
    ('UPDATE',          'Actualizar',      'Modificar un registro existente',     '#3b82f6', 'edit',         2, true),
    ('CERRAR',          'Cerrar',          'Cerrar un ticket o periodo',          '#0ea5e9', 'x-circle',     3, true),
    ('ANULAR',          'Anular',          'Anular un registro (con motivo)',     '#dc2626', 'ban',          4, true),
    ('CANCELAR',        'Cancelar',        'Cancelar una reserva u operacion',    '#ef4444', 'x',            5, true),
    ('DESACTIVAR',      'Desactivar',      'Marcar registro como inactivo',       '#94a3b8', 'circle-off',   6, true),
    ('ARCHIVAR',        'Archivar',        'Soft-delete logico',                  '#94a3b8', 'archive',      7, true),
    ('MARCAR_PRINCIPAL','Marcar principal','Designar como principal/predeterminado','#fbbf24','star',         8, true),
    ('DELETE_FISICO',   'Eliminar fisico', 'Eliminacion DDL (solo SUPER_ADMIN)',  '#7f1d1d', 'trash',        9, true),
    ('LOGIN',           'Inicio sesion',   'Login exitoso',                       '#10b981', 'log-in',      10, true),
    ('LOGOUT',          'Cierre sesion',   'Logout',                              '#6b7280', 'log-out',     11, true),
    ('EXPORT',          'Exportar',        'Exportacion de datos',                '#7c3aed', 'download',    12, true),
    ('CALCULO',         'Calculo',         'Recalculo de saldos/montos',          '#0ea5e9', 'calculator',  13, true),
    ('OCR_DETECCION',   'OCR deteccion',   'Deteccion automatica por camara',     '#8b5cf6', 'camera',      14, true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO tipo_documento (codigo, nombre, descripcion, aplica_persona, aplica_empresa, orden_display, activo) VALUES
    ('CC',           'Cedula de Ciudadania',    'Documento de identidad colombiano', true,  false, 1, true),
    ('CE',           'Cedula de Extranjeria',   'Extranjeros residentes',            true,  false, 2, true),
    ('TI',           'Tarjeta de Identidad',    'Menores 7-17 años',                 true,  false, 3, true),
    ('RC',           'Registro Civil',          'Menores de 7 años',                 true,  false, 4, true),
    ('PA',           'Pasaporte',               'Documento internacional',           true,  false, 5, true),
    ('NIT',          'NIT',                     'Numero de Identificacion Tributaria',false,true,  6, true),
    ('RUT',          'RUT',                     'Registro Unico Tributario',         false, true,  7, true),
    ('PASAPORTE',    'Pasaporte (legacy)',      'Alias historico de PA',             true,  false, 8, false),
    ('NUIP',         'NUIP',                    'Numero Unico Identificacion Personal',true,false,9, true),
    ('PEP',          'PEP',                     'Permiso Especial de Permanencia',   true,  false, 10,true),
    ('ID_EXTRANJERO','ID Extranjero',           'Identificacion emitida en exterior',true,  false, 11,true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO genero (codigo, nombre, orden_display, activo) VALUES
    ('M',     'Masculino',     1, true),
    ('F',     'Femenino',      2, true),
    ('OTRO',  'Otro',          3, true),
    ('PNR',   'Prefiero no responder', 4, true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO moneda (codigo, nombre, simbolo, decimales, orden_display, activo) VALUES
    ('COP', 'Peso Colombiano',  '$',  0, 1, true),
    ('USD', 'Dolar Americano',  'US$',2, 2, true),
    ('EUR', 'Euro',             '€',  2, 3, true),
    ('MXN', 'Peso Mexicano',    'MX$',2, 4, true),
    ('ARS', 'Peso Argentino',   'AR$',2, 5, true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO zona_horaria (codigo, nombre, offset_horas, orden_display, activo) VALUES
    ('America/Bogota',      'Colombia (Bogota)',           -5, 1, true),
    ('America/Mexico_City', 'Mexico (Ciudad de Mexico)',   -6, 2, true),
    ('America/Lima',        'Peru (Lima)',                 -5, 3, true),
    ('America/Caracas',     'Venezuela (Caracas)',         -4, 4, true),
    ('America/Buenos_Aires','Argentina (Buenos Aires)',    -3, 5, true),
    ('America/Santiago',    'Chile (Santiago)',            -3, 6, true),
    ('America/New_York',    'EE.UU. Este',                 -5, 7, true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO unidad_tarifa (codigo, nombre, minutos, orden_display, activo) VALUES
    ('MINUTO',    'Por minuto',           1,    1, true),
    ('FRACCION',  'Por fraccion',         NULL, 2, true),
    ('HORA',      'Por hora',             60,   3, true),
    ('DIA',       'Por dia (24h)',        1440, 4, true),
    ('PLANA',     'Tarifa plana (unica)', NULL, 5, true),
    ('POR_HORA',  'Por hora (alias)',     60,   6, true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO regimen_tributario (codigo, nombre, descripcion, pais_codigo, orden_display, activo) VALUES
    ('SIMPLIFICADO',       'Simplificado',         'Antiguo regimen simplificado',         'CO', 1, true),
    ('COMUN',              'Comun',                'Antiguo regimen comun',                'CO', 2, true),
    ('RESPONSABLE_IVA',    'Responsable de IVA',   'Persona/empresa responsable del IVA',  'CO', 3, true),
    ('NO_RESPONSABLE',     'No responsable de IVA','Persona no responsable',               'CO', 4, true),
    ('GRAN_CONTRIBUYENTE', 'Gran Contribuyente',   'Designado por DIAN',                   'CO', 5, true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO estado_civil (codigo, nombre, orden_display) VALUES
    ('SOLTERO',     'Soltero/a',     1),
    ('CASADO',      'Casado/a',      2),
    ('UNION_LIBRE', 'Union libre',   3),
    ('DIVORCIADO',  'Divorciado/a',  4),
    ('VIUDO',       'Viudo/a',       5),
    ('SEPARADO',    'Separado/a',    6)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO pais_codigo_placa (codigo, nombre, regex_placa, orden_display) VALUES
    ('CO', 'Colombia',  '^[A-Z]{3}\d{3}$|^[A-Z]{3}\d{2}[A-Z]$', 1),
    ('EC', 'Ecuador',   '^[A-Z]{3}\d{3,4}$',                    2),
    ('VE', 'Venezuela', '^[A-Z]{2,3}\d{2,3}[A-Z]?$',            3),
    ('PE', 'Peru',      '^[A-Z]\d[A-Z]-\d{3}$',                 4),
    ('PA', 'Panama',    '^[A-Z]{2}\d{3,4}$',                    5),
    ('MX', 'Mexico',    '^[A-Z]{3}-\d{3}-[A-Z]$',               6),
    ('US', 'EE.UU.',    '^[A-Z0-9]{1,7}$',                      7),
    ('BR', 'Brasil',    '^[A-Z]{3}\d[A-Z]\d{2}$|^[A-Z]{3}\d{4}$', 8)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO tipo_servicio_vehiculo (codigo, nombre, descripcion, orden_display) VALUES
    ('PARTICULAR',   'Particular',   'Uso personal del propietario',                1),
    ('PUBLICO',      'Publico',      'Taxi, transporte de pasajeros',               2),
    ('OFICIAL',      'Oficial',      'Entidades gubernamentales',                   3),
    ('DIPLOMATICO',  'Diplomatico',  'Cuerpo diplomatico',                          4),
    ('CARGA',        'Carga',        'Transporte de carga',                         5),
    ('EMERGENCIA',   'Emergencia',   'Ambulancia, bomberos, policia',               6)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO tipo_acceso_dispositivo (codigo, nombre, descripcion, icono, orden_display) VALUES
    ('RFID',      'RFID',           'Tarjeta o tag de proximidad',     'credit-card',  1),
    ('MANUAL',    'Manual',         'Apertura manual del operador',    'hand',         2),
    ('OCR',       'OCR',            'Reconocimiento de placa',         'camera',       3),
    ('AUTO',      'Auto',           'Apertura automatica por sensor',  'zap',          4),
    ('BLUETOOTH', 'Bluetooth',      'Pareo con dispositivo movil',     'bluetooth',    5),
    ('QR',        'QR',             'Codigo QR escaneado',             'qr-code',      6),
    ('TICKET',    'Ticket impreso', 'Codigo de barras del ticket',     'ticket',       7)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO canal_origen_reserva (codigo, nombre, icono, orden_display) VALUES
    ('WEB',         'Web',           'globe',       1),
    ('APP_ANDROID', 'App Android',   'smartphone',  2),
    ('APP_IOS',     'App iOS',       'smartphone',  3),
    ('TELEFONO',    'Telefono',      'phone',       4),
    ('PRESENCIAL',  'Presencial',    'user',        5),
    ('WHATSAPP',    'WhatsApp',      'message-circle', 6),
    ('EMAIL',       'Email',         'mail',        7)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO reporte_definicion (empresa_id, clave, nombre, descripcion, sql_template, filtros_json, columnas_json, roles_permitidos)
SELECT * FROM (VALUES
(CAST(NULL AS BIGINT), 'tickets_por_dia',
    'Tickets por dia',
    'Conteo de tickets entrados/cerrados/anulados por dia para un parqueadero y rango.',
    'SELECT DATE(fecha_hora_entrada) AS dia, estado, COUNT(*) AS cant
     FROM ticket
     WHERE parqueadero_id = :parqueaderoId
       AND fecha_hora_entrada BETWEEN :desde AND :hasta
     GROUP BY DATE(fecha_hora_entrada), estado
     ORDER BY dia, estado',
    '[{"clave":"parqueaderoId","tipo":"long","requerido":true},{"clave":"desde","tipo":"timestamp","requerido":true},{"clave":"hasta","tipo":"timestamp","requerido":true}]',
    '[{"clave":"dia","tipo":"date"},{"clave":"estado","tipo":"string"},{"clave":"cant","tipo":"long"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO'),

(CAST(NULL AS BIGINT), 'ingresos_por_metodo',
    'Ingresos por metodo de pago',
    'Suma de pagos completados por metodo en un periodo.',
    'SELECT metodo, SUM(monto) AS total, COUNT(*) AS cant
     FROM pago
     WHERE estado = ''COMPLETADO''
       AND fecha_hora BETWEEN :desde AND :hasta
     GROUP BY metodo
     ORDER BY total DESC',
    '[{"clave":"desde","tipo":"timestamp","requerido":true},{"clave":"hasta","tipo":"timestamp","requerido":true}]',
    '[{"clave":"metodo","tipo":"string"},{"clave":"total","tipo":"decimal"},{"clave":"cant","tipo":"long"}]',
    'ADMIN,SUPER_ADMIN'),

(CAST(NULL AS BIGINT), 'top_vehiculos',
    'Top vehiculos por visitas',
    'Vehiculos con mas tickets en el periodo.',
    'SELECT v.placa, COUNT(*) AS visitas, SUM(t.monto_calculado) AS gasto_total
     FROM ticket t JOIN vehiculo v ON t.vehiculo_id = v.id
     WHERE t.fecha_hora_entrada BETWEEN :desde AND :hasta
     GROUP BY v.placa
     ORDER BY visitas DESC
     LIMIT :limite',
    '[{"clave":"desde","tipo":"timestamp","requerido":true},{"clave":"hasta","tipo":"timestamp","requerido":true},{"clave":"limite","tipo":"integer","default":50}]',
    '[{"clave":"placa","tipo":"string"},{"clave":"visitas","tipo":"long"},{"clave":"gasto_total","tipo":"decimal"}]',
    'ADMIN,SUPER_ADMIN'),

(CAST(NULL AS BIGINT), 'ocupacion_actual',
    'Ocupacion actual de puntos',
    'Cuantos puntos ocupados vs libres por parqueadero.',
    'SELECT pa.id AS parqueadero_id, pa.nombre AS parqueadero,
            COUNT(DISTINCT pp.id) AS total_puntos,
            COUNT(DISTINCT t.id) AS ocupados
     FROM parqueadero pa
     LEFT JOIN nivel n ON n.parqueadero_id = pa.id
     LEFT JOIN seccion s ON s.nivel_id = n.id
     LEFT JOIN sub_seccion ss ON ss.seccion_id = s.id
     LEFT JOIN punto_parqueo pp ON pp.sub_seccion_id = ss.id
     LEFT JOIN ticket t ON t.punto_parqueo_id = pp.id AND t.estado = ''EN_CURSO''
     WHERE pa.id = :parqueaderoId
     GROUP BY pa.id, pa.nombre',
    '[{"clave":"parqueaderoId","tipo":"long","requerido":true}]',
    '[{"clave":"parqueadero_id","tipo":"long"},{"clave":"parqueadero","tipo":"string"},{"clave":"total_puntos","tipo":"long"},{"clave":"ocupados","tipo":"long"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO,OPERARIO_CAJA'),

(CAST(NULL AS BIGINT), 'facturas_pendientes',
    'Facturas pendientes de pago',
    'Facturas en estado PENDIENTE con monto y antiguedad.',
    'SELECT f.id, f.valor_total, f.fecha_hora,
            EXTRACT(DAY FROM (CURRENT_TIMESTAMP - f.fecha_hora))::integer AS dias_atras,
            f.placa_snapshot AS placa
     FROM factura f
     WHERE f.estado = ''PENDIENTE''
       AND f.parqueadero_id = :parqueaderoId
     ORDER BY f.fecha_hora ASC
     LIMIT :limite',
    '[{"clave":"parqueaderoId","tipo":"long","requerido":true},{"clave":"limite","tipo":"integer","default":200}]',
    '[{"clave":"id","tipo":"long"},{"clave":"valor_total","tipo":"decimal"},{"clave":"fecha_hora","tipo":"timestamp"},{"clave":"dias_atras","tipo":"integer"},{"clave":"placa","tipo":"string"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO'),

(CAST(NULL AS BIGINT), 'operadores_actividad',
    'Actividad de operadores',
    'Tickets cerrados y pagos cobrados por operador.',
    'SELECT t.cerrado_por_usuario_id AS usuario_id,
            t.operador_salida_nombre_snapshot AS operador,
            COUNT(*) AS tickets_cerrados,
            SUM(t.monto_calculado) AS total_cobrado
     FROM ticket t
     WHERE t.estado = ''CERRADO''
       AND t.fecha_hora_salida BETWEEN :desde AND :hasta
       AND t.parqueadero_id = :parqueaderoId
     GROUP BY t.cerrado_por_usuario_id, t.operador_salida_nombre_snapshot
     ORDER BY tickets_cerrados DESC',
    '[{"clave":"parqueaderoId","tipo":"long","requerido":true},{"clave":"desde","tipo":"timestamp","requerido":true},{"clave":"hasta","tipo":"timestamp","requerido":true}]',
    '[{"clave":"usuario_id","tipo":"long"},{"clave":"operador","tipo":"string"},{"clave":"tickets_cerrados","tipo":"long"},{"clave":"total_cobrado","tipo":"decimal"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO')
) AS r(empresa_id, clave, nombre, descripcion, sql_template, filtros_json, columnas_json, roles_permitidos)
WHERE NOT EXISTS (
    SELECT 1 FROM reporte_definicion rd WHERE rd.empresa_id IS NULL AND rd.clave = r.clave
);

INSERT INTO reporte_definicion (empresa_id, clave, nombre, descripcion, sql_template, filtros_json, columnas_json, roles_permitidos)
SELECT * FROM (VALUES
(CAST(NULL AS BIGINT), 'vehiculos_visitantes_activos',
    'Vehiculos visitantes activos',
    'Vehiculos marcados como visitantes (sin persona) con actividad reciente.',
    'SELECT v.placa, v.color, v.ultima_actividad,
            tv.nombre AS tipo_vehiculo
     FROM vehiculo v
     LEFT JOIN tipo_vehiculo tv ON v.tipo_vehiculo_id = tv.id
     WHERE v.es_visitante = true
       AND v.activo = true
       AND v.ultima_actividad >= :desde
     ORDER BY v.ultima_actividad DESC
     LIMIT :limite',
    '[{"clave":"desde","tipo":"timestamp","requerido":true},{"clave":"limite","tipo":"integer","default":200}]',
    '[{"clave":"placa","tipo":"string"},{"clave":"color","tipo":"string"},{"clave":"ultima_actividad","tipo":"timestamp"},{"clave":"tipo_vehiculo","tipo":"string"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO'),

(CAST(NULL AS BIGINT), 'ingresos_diarios',
    'Ingresos diarios',
    'Total cobrado por dia (pagos completados) en un rango.',
    'SELECT DATE(fecha_hora) AS dia, SUM(monto) AS total, COUNT(*) AS cant_pagos
     FROM pago
     WHERE estado = ''COMPLETADO''
       AND fecha_hora BETWEEN :desde AND :hasta
     GROUP BY DATE(fecha_hora)
     ORDER BY dia',
    '[{"clave":"desde","tipo":"timestamp","requerido":true},{"clave":"hasta","tipo":"timestamp","requerido":true}]',
    '[{"clave":"dia","tipo":"date"},{"clave":"total","tipo":"decimal"},{"clave":"cant_pagos","tipo":"long"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO'),

(CAST(NULL AS BIGINT), 'suscripciones_por_vencer',
    'Suscripciones por vencer',
    'Suscripciones que vencen en los proximos N dias.',
    'SELECT s.id, v.placa, s.tipo, s.fecha_fin,
            EXTRACT(DAY FROM (s.fecha_fin - CURRENT_TIMESTAMP))::integer AS dias_para_vencer
     FROM suscripcion s
     JOIN vehiculo v ON s.vehiculo_id = v.id
     WHERE s.estado = ''ACTIVA''
       AND s.fecha_fin BETWEEN CURRENT_TIMESTAMP AND CURRENT_TIMESTAMP + (:dias || '' days'')::interval
     ORDER BY s.fecha_fin ASC',
    '[{"clave":"dias","tipo":"integer","default":7}]',
    '[{"clave":"id","tipo":"long"},{"clave":"placa","tipo":"string"},{"clave":"tipo","tipo":"string"},{"clave":"fecha_fin","tipo":"timestamp"},{"clave":"dias_para_vencer","tipo":"integer"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO'),

(CAST(NULL AS BIGINT), 'cierre_caja_pendiente',
    'Cajas con cierre pendiente',
    'Cajas abiertas que ya deberian estar cerradas (mas de 12h).',
    'SELECT c.id, c.usuario_id, c.abierta_en, c.fondo_inicial,
            EXTRACT(HOUR FROM (CURRENT_TIMESTAMP - c.abierta_en))::integer AS horas_abierta
     FROM caja c
     WHERE c.estado = ''ABIERTA''
       AND c.abierta_en < CURRENT_TIMESTAMP - INTERVAL ''12 hours''
     ORDER BY c.abierta_en ASC',
    '[]',
    '[{"clave":"id","tipo":"long"},{"clave":"usuario_id","tipo":"long"},{"clave":"abierta_en","tipo":"timestamp"},{"clave":"fondo_inicial","tipo":"decimal"},{"clave":"horas_abierta","tipo":"integer"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO'),

(CAST(NULL AS BIGINT), 'tickets_anulados',
    'Tickets anulados con motivos',
    'Listado de tickets anulados con motivo y operador.',
    'SELECT t.id, t.placa_snapshot AS placa, t.fecha_hora_entrada, t.anulado_en,
            t.motivo_anulacion, t.operador_entrada_nombre_snapshot AS operador
     FROM ticket t
     WHERE t.estado = ''ANULADO''
       AND t.anulado_en BETWEEN :desde AND :hasta
       AND t.parqueadero_id = :parqueaderoId
     ORDER BY t.anulado_en DESC',
    '[{"clave":"parqueaderoId","tipo":"long","requerido":true},{"clave":"desde","tipo":"timestamp","requerido":true},{"clave":"hasta","tipo":"timestamp","requerido":true}]',
    '[{"clave":"id","tipo":"long"},{"clave":"placa","tipo":"string"},{"clave":"fecha_hora_entrada","tipo":"timestamp"},{"clave":"anulado_en","tipo":"timestamp"},{"clave":"motivo_anulacion","tipo":"string"},{"clave":"operador","tipo":"string"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO'),

(CAST(NULL AS BIGINT), 'resoluciones_dian_agotandose',
    'Resoluciones DIAN agotandose',
    'Resoluciones vigentes con consecutivo cercano al rango_final.',
    'SELECT rd.id, rd.numero_resolucion, rd.consecutivo_actual, rd.rango_final,
            (rd.rango_final - rd.consecutivo_actual) AS disponibles,
            rd.vigente_hasta
     FROM resolucion_dian rd
     WHERE rd.archivada_en IS NULL
       AND (rd.rango_final - rd.consecutivo_actual) < :umbral
     ORDER BY disponibles ASC',
    '[{"clave":"umbral","tipo":"integer","default":100}]',
    '[{"clave":"id","tipo":"long"},{"clave":"numero_resolucion","tipo":"string"},{"clave":"consecutivo_actual","tipo":"long"},{"clave":"rango_final","tipo":"long"},{"clave":"disponibles","tipo":"long"},{"clave":"vigente_hasta","tipo":"date"}]',
    'ADMIN,SUPER_ADMIN'),

(CAST(NULL AS BIGINT), 'convenios_uso_mensual',
    'Uso de convenios mensual',
    'Conteo de validaciones de convenio por mes.',
    'SELECT c.nombre_comercio, DATE_TRUNC(''month'', vc.fecha_aplicacion) AS mes,
            COUNT(*) AS validaciones, SUM(vc.descuento_aplicado) AS descuento_total
     FROM validacion_compra vc
     JOIN convenio c ON vc.convenio_id = c.id
     WHERE vc.fecha_aplicacion BETWEEN :desde AND :hasta
     GROUP BY c.nombre_comercio, DATE_TRUNC(''month'', vc.fecha_aplicacion)
     ORDER BY mes DESC, validaciones DESC',
    '[{"clave":"desde","tipo":"timestamp","requerido":true},{"clave":"hasta","tipo":"timestamp","requerido":true}]',
    '[{"clave":"nombre_comercio","tipo":"string"},{"clave":"mes","tipo":"date"},{"clave":"validaciones","tipo":"long"},{"clave":"descuento_total","tipo":"decimal"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO'),

(CAST(NULL AS BIGINT), 'rotacion_promedio',
    'Rotacion promedio por punto',
    'Promedio de tickets cerrados por punto en el periodo.',
    'SELECT pp.nombre AS punto, COUNT(t.id) AS tickets,
            AVG(EXTRACT(EPOCH FROM (t.fecha_hora_salida - t.fecha_hora_entrada))/60)::integer AS minutos_promedio
     FROM punto_parqueo pp
     LEFT JOIN ticket t ON t.punto_parqueo_id = pp.id
       AND t.estado = ''CERRADO''
       AND t.fecha_hora_entrada BETWEEN :desde AND :hasta
     WHERE pp.id IN (SELECT id FROM punto_parqueo WHERE archivado_en IS NULL)
     GROUP BY pp.nombre
     ORDER BY tickets DESC
     LIMIT :limite',
    '[{"clave":"desde","tipo":"timestamp","requerido":true},{"clave":"hasta","tipo":"timestamp","requerido":true},{"clave":"limite","tipo":"integer","default":50}]',
    '[{"clave":"punto","tipo":"string"},{"clave":"tickets","tipo":"long"},{"clave":"minutos_promedio","tipo":"integer"}]',
    'ADMIN,SUPER_ADMIN,ADMIN_PARQUEADERO')

) AS r(empresa_id, clave, nombre, descripcion, sql_template, filtros_json, columnas_json, roles_permitidos)
WHERE NOT EXISTS (
    SELECT 1 FROM reporte_definicion rd WHERE rd.empresa_id IS NULL AND rd.clave = r.clave
);

-- Lo que cada empresa tiene por su cuenta. Se llama también al crear una empresa.
CREATE OR REPLACE PROCEDURE sembrar_empresa(nueva bigint) LANGUAGE sql AS $sembrar$

INSERT INTO empresa_config (empresa_id, clave, valor, tipo, valor_min, valor_max, descripcion, categoria)
SELECT nueva, c.clave, c.valor, c.tipo, c.valor_min, c.valor_max, c.descripcion, c.categoria FROM (VALUES
    ('motivo.min_chars',                   '10',        'INTEGER', 5,    50,   'Largo minimo del motivo en anulaciones', 'motivos'),
    ('motivo.max_chars',                   '500',       'INTEGER', 100,  2000, 'Largo maximo del motivo', 'motivos'),
    ('placa.regex',                        '^[A-Z]{3}\d{3}$|^[A-Z]{3}\d{2}[A-Z]$', 'REGEX', NULL, NULL, 'Formato valido de placa', 'vehiculo'),
    ('placa.visitante_prefix',             'VIS-',      'STRING',  NULL, NULL, 'Prefijo para placas generadas a visitantes', 'vehiculo'),
    ('placa.requiere_uppercase',           'true',      'BOOLEAN', NULL, NULL, 'Normalizar placas a mayusculas al guardar', 'vehiculo'),
    ('suscripcion.mensual_dias',           '30',        'INTEGER', 1,    365,  'Duracion en dias de una suscripcion mensual', 'suscripciones'),
    ('suscripcion.pase_dia_horas',         '24',        'INTEGER', 1,    168,  'Duracion en horas del pase de dia', 'suscripciones'),
    ('suscripcion.abono_dias_vigencia',    '365',       'INTEGER', 30,   3650, 'Vigencia del saldo prepagado', 'suscripciones'),
    ('suscripcion.aviso_vencimiento_dias_antes', '3',   'INTEGER', 0,    30,   'Dias antes para avisar vencimiento', 'suscripciones'),
    ('ocr.cooldown_segundos',              '30',        'INTEGER', 5,    600,  'Segundos antes de procesar misma placa de nuevo', 'ocr'),
    ('ocr.min_voting_confidence',          '0.66',      'DECIMAL', 0,    1,    'Confianza minima de voting para aceptar lectura', 'ocr'),
    ('audit_log.default_page_size',        '50',        'INTEGER', 10,   200,  'Tamaño de pagina por defecto', 'auditoria'),
    ('audit_log.max_page_size',            '200',       'INTEGER', 50,   1000, 'Tamaño maximo de pagina', 'auditoria'),
    ('reportes.max_filas',                 '5000',      'INTEGER', 100,  100000,'Limite de filas por reporte', 'reportes'),
    ('formato.fecha',                      'dd/MM/yyyy','STRING',  NULL, NULL, 'Formato de fecha para presentacion', 'formato'),
    ('formato.fecha_hora',                 'dd/MM/yyyy HH:mm', 'STRING', NULL, NULL, 'Formato fecha+hora', 'formato'),
    ('formato.moneda_codigo',              'COP',       'STRING',  NULL, NULL, 'Codigo de moneda por defecto', 'formato'),
    ('formato.moneda_simbolo',             '$',         'STRING',  NULL, NULL, 'Simbolo de moneda', 'formato'),
    ('formato.decimal_separator',          ',',         'STRING',  NULL, NULL, 'Separador decimal', 'formato'),
    ('formato.thousand_separator',         '.',         'STRING',  NULL, NULL, 'Separador de miles', 'formato'),
    ('formato.zona_horaria',               'America/Bogota', 'STRING', NULL, NULL, 'Zona horaria por defecto', 'formato'),
    ('registro.email_obligatorio',         'false',     'BOOLEAN', NULL, NULL, 'Email obligatorio al registrar persona', 'registro'),
    ('registro.telefono_obligatorio',      'true',      'BOOLEAN', NULL, NULL, 'Telefono obligatorio', 'registro'),
    ('registro.fecha_nacimiento_obligatoria','false',   'BOOLEAN', NULL, NULL, 'Fecha de nacimiento obligatoria', 'registro'),
    ('factura.numerar_automatico',         'true',      'BOOLEAN', NULL, NULL, 'Numeracion automatica de facturas', 'facturacion'),
    ('ticket.tiempo_gracia_minutos_default','5',        'INTEGER', 0,    60,   'Minutos de gracia default al cerrar ticket', 'ticket')
) AS c(clave, valor, tipo, valor_min, valor_max, descripcion, categoria)
ON CONFLICT (empresa_id, clave) DO NOTHING;

INSERT INTO empresa_metodo_pago (empresa_id, codigo, nombre, color_hex, icono, orden_display)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display FROM (VALUES
    ('EFECTIVO',    'Efectivo',           '#10b981', 'banknote',     1),
    ('TARJETA',     'Tarjeta',            '#3b82f6', 'credit-card',  2),
    ('NEQUI',       'Nequi',              '#ec4899', 'smartphone',   3),
    ('DAVIPLATA',   'Daviplata',          '#dc2626', 'smartphone',   4),
    ('PSE',         'PSE',                '#0ea5e9', 'banknote',     5),
    ('TRANSFERENCIA','Transferencia',     '#6366f1', 'arrow-right',  6),
    ('CHEQUE',      'Cheque',             '#94a3b8', 'file-text',    7),
    ('SALDO_PREPAGO','Saldo prepago',     '#fbbf24', 'wallet',       8),
    ('APP',         'App movil',          '#8b5cf6', 'smartphone',   9),
    ('OTRO',        'Otro',               '#6b7280', 'help-circle', 10)
) AS c(codigo, nombre, color_hex, icono, orden_display)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO estado_ticket (empresa_id, codigo, nombre, color_hex, icono, orden_display, es_final)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display, c.es_final FROM (VALUES
    ('EN_CURSO',   'En curso',   '#3b82f6', 'play',         1, false),
    ('CERRADO',    'Cerrado',    '#10b981', 'check-circle', 2, true),
    ('ANULADO',    'Anulado',    '#dc2626', 'ban',          3, true),
    ('ABANDONADO', 'Abandonado', '#94a3b8', 'archive',      4, true)
) AS c(codigo, nombre, color_hex, icono, orden_display, es_final)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO estado_factura (empresa_id, codigo, nombre, color_hex, icono, orden_display, es_final)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display, c.es_final FROM (VALUES
    ('PENDIENTE',  'Pendiente',  '#f59e0b', 'clock',        1, false),
    ('PAGADA',     'Pagada',     '#10b981', 'check-circle', 2, true),
    ('ANULADA',    'Anulada',    '#dc2626', 'ban',          3, true),
    ('VENCIDA',    'Vencida',    '#7f1d1d', 'alert-circle', 4, false)
) AS c(codigo, nombre, color_hex, icono, orden_display, es_final)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO estado_pago (empresa_id, codigo, nombre, color_hex, icono, orden_display, es_final)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display, c.es_final FROM (VALUES
    ('PENDIENTE',  'Pendiente',  '#f59e0b', 'clock',        1, false),
    ('COMPLETADO', 'Completado', '#10b981', 'check-circle', 2, true),
    ('FALLIDO',    'Fallido',    '#dc2626', 'x-circle',     3, true),
    ('ANULADO',    'Anulado',    '#7f1d1d', 'ban',          4, true),
    ('REVERSADO',  'Reversado',  '#94a3b8', 'undo-2',       5, true)
) AS c(codigo, nombre, color_hex, icono, orden_display, es_final)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO estado_suscripcion (empresa_id, codigo, nombre, color_hex, icono, orden_display, es_final)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display, c.es_final FROM (VALUES
    ('ACTIVA',     'Activa',     '#10b981', 'play',         1, false),
    ('VENCIDA',    'Vencida',    '#f59e0b', 'clock',        2, true),
    ('CANCELADA',  'Cancelada',  '#dc2626', 'x-circle',     3, true),
    ('AGOTADA',    'Agotada',    '#94a3b8', 'minus-circle', 4, true),
    ('SUSPENDIDA', 'Suspendida', '#7c3aed', 'pause',        5, false)
) AS c(codigo, nombre, color_hex, icono, orden_display, es_final)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO estado_caja (empresa_id, codigo, nombre, color_hex, icono, orden_display, es_final)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display, c.es_final FROM (VALUES
    ('ABIERTA',     'Abierta',     '#10b981', 'play',         1, false),
    ('CERRADA',     'Cerrada',     '#94a3b8', 'lock',         2, true),
    ('EN_REVISION', 'En revision', '#f59e0b', 'eye',          3, false),
    ('AUDITADA',    'Auditada',    '#3b82f6', 'check-circle', 4, true)
) AS c(codigo, nombre, color_hex, icono, orden_display, es_final)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO tipo_movimiento_caja (empresa_id, codigo, nombre, color_hex, icono, orden_display, es_ingreso)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display, c.es_ingreso FROM (VALUES
    ('INGRESO_PAGO', 'Ingreso por pago', '#10b981', 'plus-circle',  1, true),
    ('RETIRO',       'Retiro',           '#dc2626', 'minus-circle', 2, false),
    ('DEPOSITO',     'Deposito',         '#3b82f6', 'arrow-down',   3, true),
    ('AJUSTE',       'Ajuste',           '#f59e0b', 'edit',         4, true),
    ('REVERSO',      'Reverso',          '#94a3b8', 'undo-2',       5, false)
) AS c(codigo, nombre, color_hex, icono, orden_display, es_ingreso)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO tipo_movimiento_saldo (empresa_id, codigo, nombre, color_hex, icono, orden_display, es_ingreso)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display, c.es_ingreso FROM (VALUES
    ('ABONO',          'Abono',          '#10b981', 'plus-circle',  1, true),
    ('CONSUMO',        'Consumo',        '#3b82f6', 'arrow-right',  2, false),
    ('REVERSO',        'Reverso',        '#94a3b8', 'undo-2',       3, true),
    ('AJUSTE_MANUAL',  'Ajuste manual',  '#f59e0b', 'edit',         4, true)
) AS c(codigo, nombre, color_hex, icono, orden_display, es_ingreso)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO tipo_descuento_convenio (empresa_id, codigo, nombre, color_hex, icono, orden_display)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display FROM (VALUES
    ('MONTO_FIJO',     'Monto fijo',     '#3b82f6', 'dollar-sign',  1),
    ('PORCENTAJE',     'Porcentaje',     '#10b981', 'percent',      2),
    ('MINUTOS_GRATIS', 'Minutos gratis', '#fbbf24', 'clock',        3)
) AS c(codigo, nombre, color_hex, icono, orden_display)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO origen_factura (empresa_id, codigo, nombre, color_hex, icono, orden_display)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display FROM (VALUES
    ('MANUAL',   'Manual',                  '#3b82f6', 'edit',         1),
    ('AUTO',     'Automatica (cierre)',     '#10b981', 'zap',          2),
    ('BACKFILL', 'Backfill (correccion)',   '#f59e0b', 'history',      3),
    ('OCR',      'OCR (deteccion)',         '#8b5cf6', 'camera',       4)
) AS c(codigo, nombre, color_hex, icono, orden_display)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO empresa_validacion_campo (empresa_id, entidad, campo, requerido, longitud_min, longitud_max, valor_min, valor_max, regex, mensaje_error)
SELECT nueva, c.entidad, c.campo, c.requerido, c.longitud_min, c.longitud_max, c.valor_min, c.valor_max, c.regex, c.mensaje_error FROM (VALUES
    ('persona', 'nombre',           true,  2,    100,  NULL, NULL, NULL, 'El nombre es obligatorio (2-100 chars)'),
    ('persona', 'apellido',         true,  2,    100,  NULL, NULL, NULL, 'El apellido es obligatorio (2-100 chars)'),
    ('persona', 'correo',           false, 5,    200,  NULL, NULL, '^[^@\s]+@[^@\s]+\.[^@\s]+$', 'Correo invalido'),
    ('persona', 'telefono',         true,  7,    20,   NULL, NULL, '^[0-9+\-\s()]+$', 'Telefono: solo numeros, +, -, espacios, parentesis'),
    ('persona', 'numero_documento', true,  4,    50,   NULL, NULL, '^[A-Za-z0-9\-]+$', 'Documento alfanumerico'),
    ('vehiculo', 'placa',           true,  4,    20,   NULL, NULL, '^[A-Z]{3}\d{3}$|^[A-Z]{3}\d{2}[A-Z]$|^VIS-.*$', 'Placa colombiana o visitante'),
    ('vehiculo', 'color',           false, 2,    50,   NULL, NULL, NULL, 'Color: 2-50 chars'),
    ('vehiculo', 'marca',           false, 1,    100,  NULL, NULL, NULL, 'Marca: 1-100 chars'),
    ('vehiculo', 'modelo',          false, 1,    100,  NULL, NULL, NULL, 'Modelo: 1-100 chars'),
    ('empresa', 'nombre',           true,  3,    200,  NULL, NULL, NULL, 'Nombre empresa: 3-200 chars'),
    ('empresa', 'nit',              false, 6,    30,   NULL, NULL, '^[0-9\-]+$', 'NIT: solo numeros y guion'),
    ('empresa', 'correo_contacto',  false, 5,    200,  NULL, NULL, '^[^@\s]+@[^@\s]+\.[^@\s]+$', 'Correo de contacto invalido'),
    ('parqueadero', 'nombre',       true,  3,    200,  NULL, NULL, NULL, 'Nombre parqueadero: 3-200 chars'),
    ('parqueadero', 'direccion',    false, 5,    300,  NULL, NULL, NULL, 'Direccion: 5-300 chars'),
    ('tarifa', 'valor',             true,  NULL, NULL, 0,    1000000, NULL, 'Valor 0 a 1M'),
    ('tarifa', 'iva_porcentaje',    false, NULL, NULL, 0,    100,  NULL, 'IVA 0-100%'),
    ('factura', 'observaciones',    false, NULL, 1000, NULL, NULL, NULL, 'Max 1000 chars'),
    ('pago', 'monto',               true,  NULL, NULL, 0.01, 100000000, NULL, 'Monto > 0'),
    ('reserva', 'notas',            false, NULL, 1000, NULL, NULL, NULL, 'Max 1000 chars'),
    ('convenio', 'nombre_comercio', true,  3,    200,  NULL, NULL, NULL, 'Nombre comercio: 3-200 chars')
) AS c(entidad, campo, requerido, longitud_min, longitud_max, valor_min, valor_max, regex, mensaje_error)
ON CONFLICT (empresa_id, entidad, campo) DO NOTHING;

INSERT INTO tipo_resolucion_dian (empresa_id, codigo, nombre, color_hex, icono, orden_display)
SELECT nueva, c.codigo, c.nombre, c.color_hex, c.icono, c.orden_display FROM (VALUES
    ('POS',                  'POS',                       '#3b82f6', 'receipt',    1),
    ('FACTURA_ELECTRONICA',  'Factura electronica',       '#10b981', 'file-text',  2),
    ('CONTINGENCIA',         'Contingencia',              '#f59e0b', 'alert-triangle', 3)
) AS c(codigo, nombre, color_hex, icono, orden_display)
ON CONFLICT (empresa_id, codigo) DO NOTHING;

INSERT INTO empresa_config (empresa_id, clave, valor, tipo, valor_min, valor_max, descripcion, categoria)
SELECT nueva, c.clave, c.valor, c.tipo, c.valor_min, c.valor_max, c.descripcion, c.categoria FROM (VALUES
    ('factura.email_automatico',                  'false',                             'BOOLEAN', NULL, NULL, 'Enviar factura por email automaticamente al emitir', 'facturacion'),
    ('factura.formato_numero',                    '{prefijo}-{consecutivo:06d}',       'STRING',  NULL, NULL, 'Plantilla para el numero de factura', 'facturacion'),
    ('caja.requiere_apertura_para_cobrar',        'false',                             'BOOLEAN', NULL, NULL, 'Operador necesita caja abierta para registrar pagos', 'caja'),
    ('caja.max_diferencia_warn',                  '1000',                              'DECIMAL', 0,    NULL, 'Diferencia maxima de arqueo sin advertencia', 'caja'),
    ('caja.cierre_obligatorio_diario',            'true',                              'BOOLEAN', NULL, NULL, 'Forzar cierre de caja al fin del dia', 'caja'),
    ('seguridad.password_min_length',             '8',                                 'INTEGER', 6,    32,   'Longitud minima de password al registrar', 'seguridad'),
    ('seguridad.password_requiere_simbolos',      'false',                             'BOOLEAN', NULL, NULL, 'Password debe incluir caracteres especiales', 'seguridad'),
    ('seguridad.jwt_expiracion_minutos',          '60',                                'INTEGER', 5,    1440, 'Expiracion del access token en minutos', 'seguridad'),
    ('seguridad.bloqueo_intentos_fallidos',       '5',                                 'INTEGER', 3,    20,   'Numero de intentos fallidos antes de bloquear cuenta', 'seguridad'),
    ('notificacion.email_habilitado',             'true',                              'BOOLEAN', NULL, NULL, 'Enviar notificaciones por email', 'notificacion'),
    ('notificacion.websocket_habilitado',         'true',                              'BOOLEAN', NULL, NULL, 'Push notifications via WebSocket', 'notificacion')
) AS c(clave, valor, tipo, valor_min, valor_max, descripcion, categoria)
ON CONFLICT (empresa_id, clave) DO NOTHING;

$sembrar$;

DO $$
DECLARE cada bigint;
BEGIN
    FOR cada IN SELECT id FROM empresa ORDER BY id LOOP
        CALL sembrar_empresa(cada);
    END LOOP;
END $$;
