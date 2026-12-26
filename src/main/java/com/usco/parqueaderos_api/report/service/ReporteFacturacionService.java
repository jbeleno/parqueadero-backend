package com.usco.parqueaderos_api.report.service;

import com.usco.parqueaderos_api.report.dto.BucketFacturacionDTO;
import com.usco.parqueaderos_api.report.dto.ComparativaPeriodoDTO;
import com.usco.parqueaderos_api.report.dto.ResumenFacturacionDTO;
import com.usco.parqueaderos_api.report.dto.TopVehiculoDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.usco.parqueaderos_api.report.service.ConsultaTickets.decimal;
import static com.usco.parqueaderos_api.report.service.ConsultaTickets.dosDecimales;
import static com.usco.parqueaderos_api.report.service.ConsultaTickets.entero;

/** Lo facturado por los tickets de un parqueadero, según el día en que entraron. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReporteFacturacionService {

    private static final String DESDE_TICKETS = """
             FROM ticket t
             JOIN vehiculo v ON v.id = t.vehiculo_id
             JOIN tipo_vehiculo tv ON tv.id = v.tipo_vehiculo_id
             LEFT JOIN factura f ON f.ticket_id = t.id AND f.estado <> 'ANULADA'
             LEFT JOIN LATERAL (SELECT SUM(p.monto) AS cobrado FROM pago p
                                 WHERE p.factura_id = f.id AND p.estado = 'COMPLETADO' AND f.estado <> 'PAGADA') a ON TRUE
            WHERE t.parqueadero_id = :parqueadero
              AND t.fecha_hora_entrada >= :desde AND t.fecha_hora_entrada < :hasta
            """;
    private static final String CANTIDADES = "COUNT(f.id), COUNT(DISTINCT t.id), COUNT(DISTINCT t.vehiculo_id)";
    private static final String IMPORTES = """
            COALESCE(SUM(f.valor_total), 0),
            COALESCE(SUM(CASE WHEN f.estado = 'PAGADA' THEN f.valor_total ELSE a.cobrado END), 0),
            COALESCE(SUM(f.valor_total - COALESCE(a.cobrado, 0)) FILTER (WHERE f.estado <> 'PAGADA'), 0),
            """ + CANTIDADES;

    private final AccesoReportes acceso;
    private final ConsultaTickets tickets;

    public ResumenFacturacionDTO facturacion(Long parqueaderoId, LocalDate desde, LocalDate hasta, String agruparPor) {
        acceso.exigir(parqueaderoId);
        BucketFacturacionDTO total = conImportes(tickets.fila(
                "SELECT 'total', " + IMPORTES + DESDE_TICKETS, parqueaderoId, desde, hasta));
        List<BucketFacturacionDTO> periodos = tickets.filas(
                "SELECT DATE_TRUNC('" + unidad(agruparPor) + "', t.fecha_hora_entrada) AS periodo, " + IMPORTES
                        + DESDE_TICKETS + " GROUP BY periodo ORDER BY periodo",
                parqueaderoId, desde, hasta, Map.of()).stream().map(ReporteFacturacionService::conImportes).toList();
        double visitas = total.getVehiculosUnicos() == 0 ? 0
                : (double) total.getCantidadTickets() / total.getVehiculosUnicos();
        return ResumenFacturacionDTO.builder()
                .desde(desde).hasta(hasta).parqueaderoId(parqueaderoId).agruparPor(agruparPor)
                .totalFacturado(total.getFacturado()).totalPagado(total.getPagado()).totalPendiente(total.getPendiente())
                .cantidadFacturas(total.getCantidadFacturas()).cantidadTickets(total.getCantidadTickets())
                .vehiculosUnicos(total.getVehiculosUnicos()).visitasPromedioPorVehiculo(dosDecimales(visitas))
                .buckets(periodos)
                .build();
    }

    public List<BucketFacturacionDTO> porTipoVehiculo(Long parqueaderoId, LocalDate desde, LocalDate hasta) {
        return por("tv.nombre", " ORDER BY SUM(f.valor_total) DESC NULLS LAST", parqueaderoId, desde, hasta);
    }

    /** Tickets sueltos frente a los cubiertos por una suscripción. */
    public List<BucketFacturacionDTO> porFuente(Long parqueaderoId, LocalDate desde, LocalDate hasta) {
        return por("CASE WHEN t.suscripcion_id IS NULL THEN 'TICKET_NORMAL' ELSE 'SUSCRIPCION' END", "",
                parqueaderoId, desde, hasta);
    }

    public List<TopVehiculoDTO> topVehiculos(Long parqueaderoId, LocalDate desde, LocalDate hasta, int limite) {
        acceso.exigir(parqueaderoId);
        return tickets.filas("SELECT v.id, v.placa, COUNT(t.id), COALESCE(SUM(f.valor_total), 0)" + DESDE_TICKETS
                        + " GROUP BY v.id, v.placa ORDER BY COUNT(t.id) DESC LIMIT :limite",
                parqueaderoId, desde, hasta, Map.of("limite", limite)).stream()
                .map(f -> TopVehiculoDTO.builder().vehiculoId(entero(f[0])).placa((String) f[1])
                        .cantidadTickets(entero(f[2])).totalFacturado(decimal(f[3])).build())
                .toList();
    }

    /** El mes de la fecha de referencia contra el anterior. */
    public ComparativaPeriodoDTO comparativaMensual(Long parqueaderoId, LocalDate fechaReferencia) {
        acceso.exigir(parqueaderoId);
        LocalDate inicio = fechaReferencia.withDayOfMonth(1);
        LocalDate fin = inicio.plusMonths(1).minusDays(1);
        LocalDate inicioAnterior = inicio.minusMonths(1);
        LocalDate finAnterior = inicio.minusDays(1);
        String sql = "SELECT 'total', " + IMPORTES + DESDE_TICKETS;
        BucketFacturacionDTO actual = conImportes(tickets.fila(sql, parqueaderoId, inicio, fin));
        BucketFacturacionDTO anterior = conImportes(tickets.fila(sql, parqueaderoId, inicioAnterior, finAnterior));
        return ComparativaPeriodoDTO.builder()
                .periodoActualDesde(inicio).periodoActualHasta(fin)
                .periodoAnteriorDesde(inicioAnterior).periodoAnteriorHasta(finAnterior)
                .facturadoActual(actual.getFacturado()).facturadoAnterior(anterior.getFacturado())
                .deltaAbsoluto(actual.getFacturado() - anterior.getFacturado())
                .deltaPorcentual(variacion(actual.getFacturado(), anterior.getFacturado()))
                .ticketsActual(actual.getCantidadTickets()).ticketsAnterior(anterior.getCantidadTickets())
                .deltaTicketsPorcentual(variacion(actual.getCantidadTickets(), anterior.getCantidadTickets()))
                .build();
    }

    private List<BucketFacturacionDTO> por(String grupo, String orden, Long parqueaderoId, LocalDate desde, LocalDate hasta) {
        acceso.exigir(parqueaderoId);
        return tickets.filas("SELECT " + grupo + " AS grupo, COALESCE(SUM(f.valor_total), 0), " + CANTIDADES
                        + DESDE_TICKETS + " GROUP BY grupo" + orden, parqueaderoId, desde, hasta, Map.of()).stream()
                .map(f -> BucketFacturacionDTO.builder().periodo(String.valueOf(f[0])).facturado(decimal(f[1]))
                        .cantidadFacturas(entero(f[2])).cantidadTickets(entero(f[3])).vehiculosUnicos(entero(f[4])).build())
                .toList();
    }

    private static BucketFacturacionDTO conImportes(Object[] f) {
        return BucketFacturacionDTO.builder().periodo(String.valueOf(f[0]))
                .facturado(decimal(f[1])).pagado(decimal(f[2])).pendiente(decimal(f[3]))
                .cantidadFacturas(entero(f[4])).cantidadTickets(entero(f[5])).vehiculosUnicos(entero(f[6])).build();
    }

    private static double variacion(double actual, double anterior) {
        return anterior > 0 ? dosDecimales((actual - anterior) / anterior * 100.0) : 0.0;
    }

    private static String unidad(String agruparPor) {
        return switch (agruparPor.toLowerCase()) {
            case "semana" -> "week";
            case "mes" -> "month";
            default -> "day";
        };
    }
}
