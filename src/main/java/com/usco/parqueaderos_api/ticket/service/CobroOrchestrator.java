package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.service.strategy.CobroResult;
import com.usco.parqueaderos_api.ticket.service.strategy.CobroStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** Prueba las formas de cobro en su orden y se queda con la primera que aplica al ticket. */
@Service
@RequiredArgsConstructor
public class CobroOrchestrator {

    private final List<CobroStrategy> formasDeCobro;

    public CobroResult cobrar(Ticket ticket, LocalDateTime salida) {
        return formasDeCobro.stream()
                .flatMap(forma -> forma.intentarCobrar(ticket, salida).stream())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Ninguna forma de cobro aplica al ticket " + ticket.getId()));
    }
}
