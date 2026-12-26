package com.usco.parqueaderos_api.ticket.service.strategy;

import com.usco.parqueaderos_api.ticket.entity.Ticket;

import java.time.LocalDateTime;
import java.util.Optional;

/** Una forma de cobrar un ticket al cerrarlo. {@code @Order} dice cuál se prueba antes. */
public interface CobroStrategy {

    /** Vacío si esta forma no aplica al ticket. */
    Optional<CobroResult> intentarCobrar(Ticket ticket, LocalDateTime salida);
}
