package com.usco.parqueaderos_api.reservation.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/** Una reserva se canceló, venció o se borró: su punto puede quedar libre. */
@Getter
public class ReservaCanceladaEvent extends ApplicationEvent {

    private final Long reservaId;
    private final Long usuarioId;
    private final Long parqueaderoId;
    private final Long puntoParqueoId;

    public ReservaCanceladaEvent(Object source, Long reservaId, Long usuarioId,
                                  Long parqueaderoId, Long puntoParqueoId) {
        super(source);
        this.reservaId = reservaId;
        this.usuarioId = usuarioId;
        this.parqueaderoId = parqueaderoId;
        this.puntoParqueoId = puntoParqueoId;
    }
}
