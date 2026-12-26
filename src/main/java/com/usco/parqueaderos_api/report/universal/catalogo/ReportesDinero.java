package com.usco.parqueaderos_api.report.universal.catalogo;

import com.usco.parqueaderos_api.report.universal.ReporteSpec;

import java.util.List;

import static com.usco.parqueaderos_api.report.universal.ReporteSpec.reporte;
import static com.usco.parqueaderos_api.report.universal.catalogo.CatalogoReportes.ENCARGADOS;
import static com.usco.parqueaderos_api.report.universal.catalogo.CatalogoReportes.OPERADORES;

final class ReportesDinero {

    static final List<ReporteSpec> TODOS = List.of(
            reporte("pagos", "Pagos", OPERADORES)
                    .columna("id", "Pago", "pa.id")
                    .columna("factura_id", "Factura", "pa.factura_id")
                    .columna("fecha", "Fecha", "pa.fecha_hora")
                    .columna("metodo", "Metodo", "pa.metodo")
                    .columna("monto", "Monto", "pa.monto")
                    .columna("estado", "Estado", "pa.estado")
                    .columna("motivo_anulacion", "Motivo anulacion", "pa.motivo_anulacion")
                    .origen("pago pa JOIN factura f ON f.id = pa.factura_id")
                    .parqueadero("f.parqueadero_id")
                    .fecha("pa.fecha_hora")
                    .orden("pa.fecha_hora DESC"),
            reporte("facturas", "Facturas", ENCARGADOS)
                    .columna("id", "Factura", "f.id")
                    .columna("ticket_id", "Ticket", "f.ticket_id")
                    .columna("placa", "Placa", "v.placa")
                    .columna("fecha", "Fecha", "f.fecha_hora")
                    .columna("base", "Base imponible", "f.base_imponible")
                    .columna("iva", "IVA", "f.iva_monto")
                    .columna("total", "Total", "f.valor_total")
                    .columna("estado", "Estado", "f.estado")
                    .columna("origen", "Origen", "f.origen")
                    .origen("factura f JOIN vehiculo v ON v.id = f.vehiculo_id")
                    .parqueadero("f.parqueadero_id")
                    .fecha("f.fecha_hora")
                    .orden("f.fecha_hora DESC"),
            reporte("cajas", "Cajas y arqueos", OPERADORES)
                    .columna("id", "Caja", "c.id")
                    .columna("parqueadero", "Parqueadero", "p.nombre")
                    .columna("operador", "Operador", "u.correo")
                    .columna("nombre", "Nombre", "c.nombre")
                    .columna("fondo_inicial", "Fondo inicial", "c.fondo_inicial")
                    .columna("calculado", "Saldo calculado", "c.saldo_calculado")
                    .columna("contado", "Saldo contado", "c.saldo_contado")
                    .columna("diferencia", "Diferencia", "c.diferencia")
                    .columna("estado", "Estado", "c.estado")
                    .columna("abierta_en", "Abierta", "c.abierta_en")
                    .columna("cerrada_en", "Cerrada", "c.cerrada_en")
                    .origen("caja c JOIN parqueadero p ON p.id = c.parqueadero_id JOIN usuario u ON u.id = c.usuario_id")
                    .parqueadero("c.parqueadero_id")
                    .fecha("c.abierta_en")
                    .orden("c.abierta_en DESC"),
            reporte("movimientos-caja", "Movimientos de caja", OPERADORES)
                    .columna("id", "Movimiento", "m.id")
                    .columna("caja_id", "Caja", "m.caja_id")
                    .columna("tipo", "Tipo", "m.tipo")
                    .columna("monto", "Monto", "m.monto")
                    .columna("saldo", "Saldo", "m.saldo_resultante")
                    .columna("pago_id", "Pago", "m.pago_id")
                    .columna("motivo", "Motivo", "m.motivo")
                    .columna("operador", "Operador", "u.correo")
                    .columna("fecha", "Fecha", "m.fecha_hora")
                    .origen("movimiento_caja m JOIN caja c ON c.id = m.caja_id JOIN usuario u ON u.id = m.usuario_id")
                    .parqueadero("c.parqueadero_id")
                    .fecha("m.fecha_hora")
                    .orden("m.fecha_hora DESC"),
            reporte("cierres-dia", "Cierres diarios", ENCARGADOS)
                    .columna("id", "ID", "c.id")
                    .columna("parqueadero", "Parqueadero", "p.nombre")
                    .columna("fecha", "Fecha", "c.fecha")
                    .columna("tickets_cerrados", "Tickets", "c.tickets_cerrados")
                    .columna("total_cobrado", "Cobrado", "c.total_cobrado")
                    .columna("efectivo", "Efectivo", "c.total_efectivo")
                    .columna("tarjeta", "Tarjeta", "c.total_tarjeta")
                    .columna("otros", "Otros", "c.total_otros")
                    .columna("facturas", "Facturas", "c.facturas_emitidas")
                    .columna("pendiente", "Pendiente", "c.total_pendiente")
                    .columna("anulados", "Anulados", "c.tickets_anulados")
                    .origen("cierre_dia c JOIN parqueadero p ON p.id = c.parqueadero_id")
                    .parqueadero("c.parqueadero_id")
                    .fecha("c.fecha")
                    .orden("c.fecha DESC"));

    private ReportesDinero() {}
}
