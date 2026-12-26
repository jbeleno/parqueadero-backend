package com.usco.parqueaderos_api.billing.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Emite las facturas de tickets cobrables que se quedaron sin ella. */
@Slf4j
@Service
@RequiredArgsConstructor
public class BackfillFacturaService {

    private static final int MAX_DIAS = 90;
    private static final DateTimeFormatter MARCA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HHmmss");

    private final TicketRepository ticketRepository;
    private final EmisorFacturas emisor;
    private final ControlAcceso acceso;

    public record BackfillResult(
            boolean dryRun,
            String origenAplicado,
            Long parqueaderoId,
            LocalDateTime desde,
            LocalDateTime hasta,
            int candidatos,
            int creadas,
            int omitidos,
            List<Map<String, Object>> tickets) {}

    @Transactional
    public BackfillResult ejecutar(Long parqueaderoId, LocalDate desde, LocalDate hasta, boolean dryRun) {
        acceso.exigirSuperAdmin();
        exigirRango(desde, hasta);
        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.atTime(23, 59, 59);
        List<Ticket> candidatos = ticketRepository.findCobrablesSinFactura(parqueaderoId, inicio, fin);
        String origen = dryRun ? null : "BACKFILL_" + LocalDateTime.now().format(MARCA);

        List<Map<String, Object>> filas = new ArrayList<>();
        int creadas = 0;
        for (Ticket ticket : candidatos) {
            Map<String, Object> fila = fila(ticket);
            if (dryRun) {
                fila.put("accion", "DRY_RUN_PROYECTADO");
            } else {
                Optional<Factura> factura = emisor.emitirSiFalta(ticket, origen, null, ticket.getFechaHoraSalida());
                fila.put("accion", factura.isPresent() ? "CREADA" : "OMITIDA");
                factura.ifPresent(f -> fila.put("facturaId", f.getId()));
                if (factura.isPresent()) creadas++;
            }
            filas.add(fila);
        }
        log.info("Backfill {} parq={} rango={}..{}: candidatos={} creadas={}",
                dryRun ? "DRY_RUN" : "APPLY", parqueaderoId, desde, hasta, candidatos.size(), creadas);
        return new BackfillResult(dryRun, origen, parqueaderoId, inicio, fin, candidatos.size(), creadas,
                dryRun ? 0 : candidatos.size() - creadas, filas);
    }

    private static void exigirRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new BusinessException("desde y hasta son obligatorios (sin rango no se permite)", "ERR_MISSING_FIELDS");
        }
        if (hasta.isBefore(desde)) throw new BusinessException("hasta debe ser >= desde", "ERR_INVALID_RANGE");
        if (desde.plusDays(MAX_DIAS).isBefore(hasta)) {
            throw new BusinessException("ventana maxima permitida: " + MAX_DIAS + " dias (ejecuta en lotes mas chicos)",
                    "ERR_INVALID_RANGE");
        }
    }

    private static Map<String, Object> fila(Ticket ticket) {
        Map<String, Object> fila = new HashMap<>();
        fila.put("ticketId", ticket.getId());
        fila.put("placa", ticket.getVehiculo().getPlaca());
        fila.put("parqueaderoId", ticket.getParqueadero().getId());
        fila.put("fechaHoraEntrada", ticket.getFechaHoraEntrada().toString());
        fila.put("fechaHoraSalida", ticket.getFechaHoraSalida().toString());
        fila.put("montoCalculado", ticket.getMontoCalculado());
        return fila;
    }
}
