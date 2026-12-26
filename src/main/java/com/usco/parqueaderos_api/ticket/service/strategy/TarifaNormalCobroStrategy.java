package com.usco.parqueaderos_api.ticket.service.strategy;

import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.service.PrecioTicket;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

/** La última: cobra el precio de la estadía a quien no tiene suscripción ni saldo. */
@Component
@Order(99)
@RequiredArgsConstructor
public class TarifaNormalCobroStrategy implements CobroStrategy {

    private final PrecioTicket precios;

    @Override
    public Optional<CobroResult> intentarCobrar(Ticket ticket, LocalDateTime salida) {
        PrecioTicket.Precio precio = precios.calcular(ticket, salida);
        boolean gratis = precio.monto() == 0 && precio.descuento() == 0;
        return Optional.of(new CobroResult(precio.monto(), null,
                precio.anotar(gratis ? "Dentro de minutos de gracia" : "Cobro con tarifa normal")));
    }
}
