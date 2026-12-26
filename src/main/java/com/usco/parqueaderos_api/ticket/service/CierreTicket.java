package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.event.TicketCerradoEvent;
import com.usco.parqueaderos_api.ticket.service.strategy.CobroResult;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Cobra y cierra un ticket, lo pida una persona o la cámara de salida. */
@Component
@RequiredArgsConstructor
public class CierreTicket {

    private final CobroOrchestrator cobros;
    private final ApplicationEventPublisher eventos;

    /** El ticket tiene que venir bloqueado, para que dos salidas a la vez no lo cobren las dos. */
    @Transactional
    public CobroResult cerrar(Ticket ticket, Long operadorId, String operador) {
        if (!ticket.enCurso()) {
            throw new BusinessException("Solo se puede registrar salida de un ticket EN_CURSO. Estado actual: "
                    + ticket.getEstado(), "ERR_INVALID_TRANSITION");
        }
        LocalDateTime salida = LocalDateTime.now();
        CobroResult cobro = cobros.cobrar(ticket, salida);
        ticket.cerrar(salida, cobro.montoCobrado(), cobro.suscripcionId(), operadorId, operador);
        eventos.publishEvent(new TicketCerradoEvent(this, ticket.getId(), ticket.getParqueadero().getId(),
                ticket.getPuntoParqueo().getId()));
        return cobro;
    }
}
