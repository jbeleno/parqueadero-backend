package com.usco.parqueaderos_api.report.universal.catalogo;

import com.usco.parqueaderos_api.report.universal.ReporteSpec;

import java.util.List;

import static com.usco.parqueaderos_api.report.universal.ReporteSpec.reporte;
import static com.usco.parqueaderos_api.report.universal.catalogo.CatalogoReportes.ENCARGADOS;
import static com.usco.parqueaderos_api.report.universal.catalogo.CatalogoReportes.OPERADORES;

final class ReportesOperacion {

    private static final String CON_ACTIVIDAD_EN = """
            (EXISTS (SELECT 1 FROM ticket t WHERE t.vehiculo_id = v.id AND t.parqueadero_id %1$s) \
            OR EXISTS (SELECT 1 FROM reserva r WHERE r.vehiculo_id = v.id AND r.parqueadero_id %1$s))""";

    static final List<ReporteSpec> TODOS = List.of(
            reporte("tickets", "Tickets", OPERADORES)
                    .columna("id", "Ticket", "t.id")
                    .columna("placa", "Placa", "v.placa")
                    .columna("parqueadero", "Parqueadero", "p.nombre")
                    .columna("entrada", "Entrada", "t.fecha_hora_entrada")
                    .columna("salida", "Salida", "t.fecha_hora_salida")
                    .columna("duracion_min", "Duracion (min)",
                            "EXTRACT(EPOCH FROM (t.fecha_hora_salida - t.fecha_hora_entrada))/60")
                    .columna("estado", "Estado", "t.estado")
                    .columna("monto", "Monto", "t.monto_calculado")
                    .columna("suscripcion_id", "Suscripcion", "t.suscripcion_id")
                    .origen("ticket t JOIN vehiculo v ON v.id = t.vehiculo_id JOIN parqueadero p ON p.id = t.parqueadero_id")
                    .parqueadero("t.parqueadero_id")
                    .fecha("t.fecha_hora_entrada")
                    .orden("t.fecha_hora_entrada DESC"),
            reporte("vehiculos", "Vehiculos", ENCARGADOS)
                    .columna("id", "ID", "v.id")
                    .columna("placa", "Placa", "v.placa")
                    .columna("tipo", "Tipo", "tv.nombre")
                    .columna("color", "Color", "v.color")
                    .columna("persona", "Persona", "COALESCE(p.nombre || ' ' || p.apellido, '')")
                    .columna("documento", "Documento", "p.numero_documento")
                    .columna("activo", "Activo", "v.activo")
                    .columna("es_visitante", "Visitante", "v.es_visitante")
                    .columna("ultima_actividad", "Ultima actividad", "v.ultima_actividad")
                    .origen("vehiculo v LEFT JOIN tipo_vehiculo tv ON tv.id = v.tipo_vehiculo_id "
                            + "LEFT JOIN persona p ON p.id = v.persona_id")
                    .filtros(CON_ACTIVIDAD_EN.formatted("= :parqueaderoId"),
                            CON_ACTIVIDAD_EN.formatted("IN (SELECT id FROM parqueadero WHERE empresa_id = :empresaId)"))
                    .orden("v.id DESC"),
            reporte("tarifas", "Tarifas", ENCARGADOS)
                    .columna("id", "ID", "t.id")
                    .columna("nombre", "Nombre", "t.nombre")
                    .columna("parqueadero", "Parqueadero", "p.nombre")
                    .columna("tipo_vehiculo", "Tipo", "tv.nombre")
                    .columna("valor", "Valor", "t.valor")
                    .columna("unidad", "Unidad", "t.unidad")
                    .columna("gracia", "Gracia (min)", "t.minutos_gracia")
                    .columna("minimo", "Minimo", "t.valor_minimo")
                    .columna("cubre", "Cubre (min)", "t.minutos_cubiertos_por_minimo")
                    .columna("aplica_iva", "Aplica IVA", "t.aplica_iva")
                    .columna("iva_pct", "IVA %", "t.iva_porcentaje")
                    .columna("activo", "Activa", "t.activo")
                    .origen("tarifa t JOIN parqueadero p ON p.id = t.parqueadero_id "
                            + "LEFT JOIN tipo_vehiculo tv ON tv.id = t.tipo_vehiculo_id")
                    .parqueadero("t.parqueadero_id")
                    .orden("t.id"),
            reporte("asignaciones", "Asignaciones usuario-parqueadero", ENCARGADOS)
                    .columna("usuario", "Usuario", "u.correo")
                    .columna("parqueadero", "Parqueadero", "p.nombre")
                    .columna("rol", "Rol", "r.nombre")
                    .columna("activo", "Activo", "up.activo")
                    .columna("asignado_en", "Asignado", "up.asignado_en")
                    .columna("desasignado_en", "Desasignado", "up.desasignado_en")
                    .columna("motivo", "Motivo desasignacion", "up.motivo_desasignacion")
                    .origen("usuario_parqueadero up JOIN usuario u ON u.id = up.usuario_id "
                            + "JOIN parqueadero p ON p.id = up.parqueadero_id JOIN rol r ON r.id = up.rol_id")
                    .parqueadero("up.parqueadero_id")
                    .orden("up.asignado_en DESC"),
            reporte("audit-log", "Auditoria", ENCARGADOS)
                    .columna("id", "ID", "a.id")
                    .columna("tabla", "Tabla", "a.tabla")
                    .columna("registro_id", "Registro", "a.registro_id")
                    .columna("accion", "Accion", "a.accion")
                    .columna("usuario_id", "Usuario", "a.usuario_id")
                    .columna("motivo", "Motivo", "a.motivo")
                    .columna("endpoint", "Endpoint", "a.endpoint")
                    .columna("ip", "IP", "a.ip")
                    .columna("fecha", "Fecha", "a.fecha_hora")
                    .origen("audit_log a")
                    .filtros(null, "a.empresa_id = :empresaId")
                    .usuario("a.usuario_id")
                    .fecha("a.fecha_hora")
                    .orden("a.fecha_hora DESC"));

    private ReportesOperacion() {}
}
