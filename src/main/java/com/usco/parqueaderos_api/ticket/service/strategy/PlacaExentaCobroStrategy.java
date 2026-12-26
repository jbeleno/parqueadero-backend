package com.usco.parqueaderos_api.ticket.service.strategy;

import com.usco.parqueaderos_api.placa.service.PlacasEspecialesService;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

/** A una placa exenta no se le cobra, ni se le gasta el saldo que tuviera. */
@Component
@Order(0)
@RequiredArgsConstructor
public class PlacaExentaCobroStrategy implements CobroStrategy {

    private final PlacasEspecialesService placas;

    @Override
    public Optional<CobroResult> intentarCobrar(Ticket ticket, LocalDateTime salida) {
        return placas.exencion(ticket.getParqueadero().getId(), ticket.getVehiculo().getPlaca())
                .map(motivo -> new CobroResult(0.0, null, "Placa exenta: " + motivo));
    }
}
