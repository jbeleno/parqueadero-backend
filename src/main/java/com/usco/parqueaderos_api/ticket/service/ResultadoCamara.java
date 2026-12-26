package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.ticket.entity.Ticket;

/** Qué pasó con una placa leída por una cámara. Es lo que ve quien opera en el aviso en vivo. */
public record ResultadoCamara(Accion accion, Long ticketId, Long vehiculoId, Boolean vehiculoCreado,
                              Long puntoParqueoId, Double montoCalculado, String mensaje) {

    public enum Accion {
        ENTRADA_REGISTRADA,
        ENTRADA_DUPLICADA,
        SALIDA_REGISTRADA,
        SALIDA_CONFIRMADA_FISICA,
        SALIDA_SIN_TICKET,
        SOLO_DETECCION,
        ERROR
    }

    static ResultadoCamara sinTicket(Accion accion, String mensaje) {
        return new ResultadoCamara(accion, null, null, null, null, null, mensaje);
    }

    static ResultadoCamara deTicket(Accion accion, Ticket ticket, boolean vehiculoCreado, String mensaje) {
        return new ResultadoCamara(accion, ticket.getId(), ticket.getVehiculo().getId(), vehiculoCreado,
                ticket.getPuntoParqueo().getId(), ticket.getMontoCalculado(), mensaje);
    }
}
