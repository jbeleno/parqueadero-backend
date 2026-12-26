package com.usco.parqueaderos_api.report.service;

import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.util.Buscar;
import com.usco.parqueaderos_api.notification.dto.NotificacionDTO;
import com.usco.parqueaderos_api.notification.service.NotificationService;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.report.dto.CierreDiaDTO;
import com.usco.parqueaderos_api.report.entity.CierreDia;
import com.usco.parqueaderos_api.report.repository.CierreDiaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

/** El cierre de un parqueadero es la foto de un día: se calcula una vez y solo se rehace si se pide. */
@Service
@RequiredArgsConstructor
public class CierreDiaService {

    private final CierreDiaRepository repository;
    private final ParqueaderoRepository parqueaderos;
    private final CalculadoraCierre calculadora;
    private final AccesoReportes acceso;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public CierreDiaDTO obtener(Long parqueaderoId, LocalDate fecha) {
        acceso.exigir(parqueaderoId);
        return repository.findByParqueaderoIdAndFecha(parqueaderoId, fecha)
                .map(CierreDiaService::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("CierreDia parq=" + parqueaderoId, fecha.toEpochDay()));
    }

    /** @param forzar rehace el que haya, para cuando se facturó algo después de cerrarlo */
    @Transactional
    public CierreDiaDTO generarCierre(Long parqueaderoId, LocalDate fecha, boolean forzar) {
        Parqueadero parqueadero = acceso.exigir(parqueaderoId);
        if (forzar) repository.findByParqueaderoIdAndFecha(parqueaderoId, fecha).ifPresent(this::borrar);
        return toDTO(cerrar(parqueadero, fecha));
    }

    /** Sin nadie conectado: lo llama el job. Si alguien cerró ese día antes de que acabara, lo rehace entero. */
    @Transactional
    public void cerrarAutomatico(Long parqueaderoId, LocalDate fecha) {
        repository.findByParqueaderoIdAndFecha(parqueaderoId, fecha).filter(CierreDia::esParcial).ifPresent(this::borrar);
        cerrar(Buscar.porId(parqueaderos, "Parqueadero", parqueaderoId), fecha);
    }

    private void borrar(CierreDia anterior) {
        repository.delete(anterior);
        repository.flush();
    }

    private CierreDia cerrar(Parqueadero parqueadero, LocalDate fecha) {
        return repository.findByParqueaderoIdAndFecha(parqueadero.getId(), fecha).orElseGet(() -> {
            CierreDia cierre = repository.save(calculadora.calcular(parqueadero, fecha));
            avisar(cierre);
            return cierre;
        });
    }

    private void avisar(CierreDia cierre) {
        Long parqueaderoId = cierre.getParqueadero().getId();
        notificationService.notificarParqueadero(parqueaderoId, NotificacionDTO.builder()
                .tipo("CIERRE_DIA")
                .mensaje("Cierre del " + cierre.getFecha() + ": $" + String.format("%,.0f", cierre.getTotalCobrado())
                        + " cobrados, " + cierre.getTicketsCerrados() + " tickets")
                .parqueaderoId(parqueaderoId)
                .referenciaId(cierre.getId())
                .data(Map.of("cierreId", cierre.getId(),
                        "ticketsCerrados", cierre.getTicketsCerrados(),
                        "totalCobrado", cierre.getTotalCobrado(),
                        "totalEfectivo", cierre.getTotalEfectivo(),
                        "totalPendiente", cierre.getTotalPendiente()))
                .build());
    }

    private static CierreDiaDTO toDTO(CierreDia c) {
        return new CierreDiaDTO(c.getId(), c.getParqueadero().getId(), c.getParqueadero().getNombre(), c.getFecha(),
                c.getTicketsCerrados(), c.getTotalCobrado(), c.getTotalEfectivo(), c.getTotalTarjeta(), c.getTotalOtros(),
                c.getFacturasEmitidas(), c.getTotalPendiente(), c.getTicketsAnulados(), c.getGeneradoEn());
    }
}
