package com.usco.parqueaderos_api.report.universal.catalogo;

import com.usco.parqueaderos_api.report.universal.ReporteSpec;

import java.util.List;

import static com.usco.parqueaderos_api.report.universal.ReporteSpec.reporte;
import static com.usco.parqueaderos_api.report.universal.catalogo.CatalogoReportes.ENCARGADOS;
import static com.usco.parqueaderos_api.report.universal.catalogo.CatalogoReportes.OPERADORES;

/** Suscripciones y convenios. */
final class ReportesClientes {

    static final List<ReporteSpec> TODOS = List.of(
            reporte("suscripciones", "Suscripciones", OPERADORES)
                    .columna("id", "Suscripcion", "s.id")
                    .columna("placa", "Placa", "v.placa")
                    .columna("parqueadero", "Parqueadero", "p.nombre")
                    .columna("tipo", "Tipo", "s.tipo")
                    .columna("estado", "Estado", "s.estado")
                    .columna("inicio", "Inicio", "s.fecha_inicio")
                    .columna("fin", "Fin", "s.fecha_fin")
                    .columna("monto_pagado", "Monto pagado", "s.monto_pagado")
                    .columna("saldo", "Saldo", "s.saldo_restante")
                    .columna("punto_reservado", "Punto reservado", "s.punto_parqueo_reservado_id")
                    .origen("suscripcion s JOIN vehiculo v ON v.id = s.vehiculo_id "
                            + "JOIN parqueadero p ON p.id = s.parqueadero_id")
                    .parqueadero("s.parqueadero_id")
                    .fecha("s.fecha_inicio")
                    .orden("s.fecha_inicio DESC"),
            reporte("movimientos-saldo", "Movimientos de saldo prepago", ENCARGADOS)
                    .columna("id", "ID", "m.id")
                    .columna("suscripcion_id", "Suscripcion", "m.suscripcion_id")
                    .columna("tipo", "Tipo", "m.tipo")
                    .columna("monto", "Monto", "m.monto")
                    .columna("saldo", "Saldo resultante", "m.saldo_resultante")
                    .columna("ticket_id", "Ticket", "m.ticket_id")
                    .columna("motivo", "Motivo", "m.motivo")
                    .columna("fecha", "Fecha", "m.fecha")
                    .origen("movimiento_saldo m JOIN suscripcion s ON s.id = m.suscripcion_id")
                    .parqueadero("s.parqueadero_id")
                    .fecha("m.fecha")
                    .orden("m.fecha DESC"),
            reporte("convenios", "Convenios y descuentos", ENCARGADOS)
                    .columna("id", "ID", "c.id")
                    .columna("comercio", "Comercio", "c.nombre_comercio")
                    .columna("nit", "NIT", "c.nit_comercio")
                    .columna("parqueadero", "Parqueadero", "p.nombre")
                    .columna("tipo", "Tipo descuento", "c.tipo_descuento")
                    .columna("valor_fijo", "Valor fijo", "c.valor_descuento")
                    .columna("porcentaje", "Porcentaje", "c.porcentaje_descuento")
                    .columna("minutos_gratis", "Min. gratis", "c.minutos_gratis")
                    .columna("monto_minimo", "Monto minimo compra", "c.monto_minimo_compra")
                    .columna("vigencia_fin", "Vigencia fin", "c.fecha_fin_vigencia")
                    .columna("activo", "Activo", "c.activo")
                    .origen("convenio c JOIN parqueadero p ON p.id = c.parqueadero_id")
                    .parqueadero("c.parqueadero_id")
                    .orden("c.id DESC"),
            reporte("validaciones-compra", "Validaciones de compra (convenios)", ENCARGADOS)
                    .columna("id", "ID", "vc.id")
                    .columna("ticket_id", "Ticket", "vc.ticket_id")
                    .columna("convenio", "Convenio", "c.nombre_comercio")
                    .columna("monto_compra", "Monto compra", "vc.monto_compra")
                    .columna("folio", "Folio", "vc.folio_externo")
                    .columna("descuento", "Descuento", "vc.descuento_aplicado")
                    .columna("fecha", "Fecha", "vc.fecha_aplicacion")
                    .origen("validacion_compra vc JOIN convenio c ON c.id = vc.convenio_id")
                    .parqueadero("c.parqueadero_id")
                    .fecha("vc.fecha_aplicacion")
                    .orden("vc.fecha_aplicacion DESC"));

    private ReportesClientes() {}
}
