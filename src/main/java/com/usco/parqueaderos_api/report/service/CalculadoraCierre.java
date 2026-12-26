package com.usco.parqueaderos_api.report.service;

import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.report.entity.CierreDia;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static com.usco.parqueaderos_api.report.service.ConsultaTickets.decimal;
import static com.usco.parqueaderos_api.report.service.ConsultaTickets.entero;

/** Saca de la base lo que pasó en un parqueadero durante un día. */
@Component
@RequiredArgsConstructor
class CalculadoraCierre {

    private static final String TOTALES = """
            SELECT (SELECT COUNT(*) FROM ticket WHERE parqueadero_id = :parqueadero AND estado = 'CERRADO'
                       AND fecha_hora_salida >= :desde AND fecha_hora_salida < :hasta),
                   (SELECT COUNT(*) FROM ticket WHERE parqueadero_id = :parqueadero AND estado = 'ANULADO'
                       AND anulado_en >= :desde AND anulado_en < :hasta),
                   facturas.emitidas, facturas.pendiente,
                   cobros.total, cobros.efectivo, cobros.tarjeta
              FROM (SELECT COUNT(*) FILTER (WHERE estado <> 'ANULADA') AS emitidas,
                           SUM(valor_total - COALESCE((SELECT SUM(p.monto) FROM pago p
                                                        WHERE p.factura_id = factura.id AND p.estado = 'COMPLETADO'), 0))
                               FILTER (WHERE estado = 'PENDIENTE') AS pendiente
                      FROM factura
                     WHERE parqueadero_id = :parqueadero AND fecha_hora >= :desde AND fecha_hora < :hasta) facturas,
                   (SELECT SUM(pa.monto) AS total,
                           SUM(pa.monto) FILTER (WHERE pa.metodo = 'EFECTIVO') AS efectivo,
                           SUM(pa.monto) FILTER (WHERE pa.metodo LIKE 'TARJETA%') AS tarjeta
                      FROM pago pa JOIN factura f ON f.id = pa.factura_id
                     WHERE f.parqueadero_id = :parqueadero AND pa.estado = 'COMPLETADO'
                       AND pa.fecha_hora >= :desde AND pa.fecha_hora < :hasta) cobros
            """;

    private final EntityManager em;

    CierreDia calcular(Parqueadero parqueadero, LocalDate fecha) {
        Object[] f = (Object[]) em.createNativeQuery(TOTALES)
                .setParameter("parqueadero", parqueadero.getId())
                .setParameter("desde", fecha.atStartOfDay())
                .setParameter("hasta", fecha.plusDays(1).atStartOfDay())
                .getSingleResult();
        double cobrado = decimal(f[4]);
        double efectivo = decimal(f[5]);
        double tarjeta = decimal(f[6]);
        CierreDia cierre = new CierreDia();
        cierre.setParqueadero(parqueadero);
        cierre.setFecha(fecha);
        cierre.setTicketsCerrados((int) entero(f[0]));
        cierre.setTicketsAnulados((int) entero(f[1]));
        cierre.setFacturasEmitidas((int) entero(f[2]));
        cierre.setTotalPendiente(decimal(f[3]));
        cierre.setTotalCobrado(cobrado);
        cierre.setTotalEfectivo(efectivo);
        cierre.setTotalTarjeta(tarjeta);
        cierre.setTotalOtros(cobrado - efectivo - tarjeta);
        cierre.setGeneradoEn(LocalDateTime.now());
        return cierre;
    }
}
