package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara.Accion;
import com.usco.parqueaderos_api.ticket.service.strategy.CobroResult;
import com.usco.parqueaderos_api.vehicle.repository.VehiculoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/** Salida de un vehículo que leyó la cámara. */
@Component
@RequiredArgsConstructor
class SalidaAutomatica {

    /** Cuánto puede tardar en llegar a la cámara quien pagó en la caja. */
    private static final Duration MARGEN_SALIDA_FISICA = Duration.ofMinutes(5);

    private final TicketRepository ticketRepository;
    private final VehiculoRepository vehiculoRepository;
    private final CierreTicket cierre;

    @Transactional
    public ResultadoCamara registrar(Long parqueaderoId, String placa) {
        Optional<Ticket> abierto = ticketRepository.findEnCursoForUpdate(placa, parqueaderoId);
        return abierto.isPresent() ? cobrar(abierto.get()) : confirmarSalidaFisica(parqueaderoId, placa);
    }

    private ResultadoCamara cobrar(Ticket ticket) {
        CobroResult cobro = cierre.cerrar(ticket, null, EntradaAutomatica.OPERADOR);
        ticket.setFechaHoraSalidaFisica(ticket.getFechaHoraSalida());
        return ResultadoCamara.deTicket(Accion.SALIDA_REGISTRADA, ticket, false, cobro.mensaje());
    }

    /** Si alguien lo cobró en la caja hace un momento, solo falta anotar que el vehículo salió. */
    private ResultadoCamara confirmarSalidaFisica(Long parqueaderoId, String placa) {
        LocalDateTime ahora = LocalDateTime.now();
        return ticketRepository.findFirstByVehiculoPlacaAndParqueaderoIdOrderByFechaHoraEntradaDesc(placa, parqueaderoId)
                .filter(ticket -> Ticket.CERRADO.equals(ticket.getEstado()))
                .filter(ticket -> !ticket.getFechaHoraSalida().isBefore(ahora.minus(MARGEN_SALIDA_FISICA)))
                .map(ticket -> {
                    if (ticket.getFechaHoraSalidaFisica() == null) ticket.setFechaHoraSalidaFisica(ahora);
                    return ResultadoCamara.deTicket(Accion.SALIDA_CONFIRMADA_FISICA, ticket, false,
                            "Salida fisica confirmada — ticket ya estaba cerrado");
                })
                .orElseGet(() -> sinTicket(placa));
    }

    private ResultadoCamara sinTicket(String placa) {
        return vehiculoRepository.findByPlaca(placa)
                .map(vehiculo -> new ResultadoCamara(Accion.SALIDA_SIN_TICKET, null, vehiculo.getId(), false, null, null,
                        "No hay ticket reciente del vehiculo en este parqueadero"))
                .orElseGet(() -> ResultadoCamara.sinTicket(Accion.SALIDA_SIN_TICKET,
                        "Vehiculo no registrado — no hay ticket de entrada para esta placa"));
    }
}
