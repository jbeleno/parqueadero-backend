package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.placa.service.PlacasEspecialesService;
import com.usco.parqueaderos_api.subscription.repository.SuscripcionRepository;
import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.event.TicketCreadoEvent;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Lo que se comprueba y se guarda en toda entrada, la registre una persona o la cámara. */
@Component
@RequiredArgsConstructor
public class AperturaTicket {

    private final TicketRepository ticketRepository;
    private final SuscripcionRepository suscripcionRepository;
    private final PlacasEspecialesService placas;
    private final ApplicationEventPublisher eventos;

    /** El punto tiene que venir bloqueado, para que dos entradas a la vez no lo ocupen las dos. */
    @Transactional
    public Ticket abrir(PuntoParqueo punto, Vehiculo vehiculo, Tarifa tarifa, Long operadorId, String operador) {
        Long parqueaderoId = tarifa.getParqueadero().getId();
        placas.veto(parqueaderoId, vehiculo.getPlaca()).ifPresent(motivo -> {
            throw new BusinessException("La placa " + vehiculo.getPlaca() + " no puede entrar: " + motivo, "ERR_PLACA_VETADA");
        });
        exigirPuntoDisponible(punto, vehiculo);
        if (ticketRepository.existsByVehiculoIdAndParqueaderoIdAndEstado(vehiculo.getId(), parqueaderoId, Ticket.EN_CURSO)) {
            throw duplicado();
        }
        Ticket ticket = Ticket.abrir(punto, vehiculo, tarifa, operadorId, operador);
        try {
            ticketRepository.saveAndFlush(ticket);
        } catch (DataIntegrityViolationException e) {
            throw duplicado();
        }
        eventos.publishEvent(new TicketCreadoEvent(this, ticket.getId(), parqueaderoId, punto.getId()));
        return ticket;
    }

    private void exigirPuntoDisponible(PuntoParqueo punto, Vehiculo vehiculo) {
        if (ticketRepository.existsByPuntoParqueoIdAndEstado(punto.getId(), Ticket.EN_CURSO)) {
            throw new BusinessException("El punto de parqueo ya esta ocupado por un vehiculo en curso", "ERR_POINT_OCCUPIED");
        }
        suscripcionRepository.findActivaByPuntoReservado(punto.getId())
                .filter(suscripcion -> !suscripcion.getVehiculo().getId().equals(vehiculo.getId()))
                .ifPresent(ajena -> {
                    throw new BusinessException("El punto esta reservado por la suscripcion #" + ajena.getId()
                            + " (placa " + ajena.getVehiculo().getPlaca() + ")", "ERR_PUNTO_RESERVADO_SUSCRIPCION");
                });
    }

    private static BusinessException duplicado() {
        return new BusinessException("El vehiculo ya tiene un ticket EN_CURSO en este parqueadero", "ERR_TICKET_DUPLICADO");
    }
}
