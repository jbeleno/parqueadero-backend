UPDATE reporte_definicion
   SET sql_template = replace(sql_template, 'fecha_apertura', 'abierta_en'),
       columnas_json = replace(columnas_json, 'fecha_apertura', 'abierta_en')
 WHERE clave = 'cierre_caja_pendiente';

UPDATE reporte_definicion
   SET sql_template = replace(sql_template, 'vc.fecha_hora', 'vc.fecha_aplicacion')
 WHERE clave = 'convenios_uso_mensual';
