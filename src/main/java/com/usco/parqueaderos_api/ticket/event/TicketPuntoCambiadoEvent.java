package com.usco.parqueaderos_api.ticket.event;

import org.springframework.context.ApplicationEvent;

/** Un vehículo que está dentro cambió de punto. */
public class TicketPuntoCambiadoEvent extends ApplicationEvent {

    private final Long ticketId;
    private final Long parqueaderoId;
    private final Long puntoParqueoAnteriorId;
    private final Long puntoParqueoNuevoId;

    public TicketPuntoCambiadoEvent(Object source, Long ticketId, Long parqueaderoId,
                                     Long puntoParqueoAnteriorId, Long puntoParqueoNuevoId) {
        super(source);
        this.ticketId = ticketId;
        this.parqueaderoId = parqueaderoId;
        this.puntoParqueoAnteriorId = puntoParqueoAnteriorId;
        this.puntoParqueoNuevoId = puntoParqueoNuevoId;
    }

    public Long getTicketId() { return ticketId; }
    public Long getParqueaderoId() { return parqueaderoId; }
    public Long getPuntoParqueoAnteriorId() { return puntoParqueoAnteriorId; }
    public Long getPuntoParqueoNuevoId() { return puntoParqueoNuevoId; }
}
