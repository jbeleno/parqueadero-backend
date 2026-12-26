package com.usco.parqueaderos_api.billing.listener;

import com.usco.parqueaderos_api.billing.service.EmisorFacturas;
import com.usco.parqueaderos_api.ticket.event.TicketCerradoEvent;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Emite la factura dentro de la misma transacción de la salida: o quedan las dos cosas o ninguna. */
@Component
@RequiredArgsConstructor
public class AutoFacturaListener {

    private final TicketRepository ticketRepository;
    private final EmisorFacturas emisor;

    @EventListener
    public void onTicketCerrado(TicketCerradoEvent event) {
        ticketRepository.findById(event.getTicketId()).ifPresent(ticket ->
                emisor.emitirSiFalta(ticket, EmisorFacturas.AUTO, ticket.getCerradoPorUsuarioId(), LocalDateTime.now()));
    }
}
