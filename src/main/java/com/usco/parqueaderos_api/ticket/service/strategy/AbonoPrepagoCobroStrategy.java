package com.usco.parqueaderos_api.ticket.service.strategy;

import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.subscription.entity.Suscripcion;
import com.usco.parqueaderos_api.subscription.repository.SuscripcionRepository;
import com.usco.parqueaderos_api.subscription.service.SaldoService;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.service.PrecioTicket;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

/** Descuenta el precio del saldo prepago del vehículo. Si no alcanza, lo que falta queda por facturar. */
@Component
@Order(2)
@RequiredArgsConstructor
public class AbonoPrepagoCobroStrategy implements CobroStrategy {

    private final SuscripcionRepository suscripcionRepository;
    private final SaldoService saldos;
    private final PrecioTicket precios;

    @Override
    public Optional<CobroResult> intentarCobrar(Ticket ticket, LocalDateTime salida) {
        return suscripcionRepository.findAbonoActivoForUpdate(ticket.getVehiculo().getId(), ticket.getParqueadero().getId())
                .map(abono -> cobrar(abono, ticket, precios.calcular(ticket, salida)));
    }

    private CobroResult cobrar(Suscripcion abono, Ticket ticket, PrecioTicket.Precio precio) {
        if (precio.monto() <= 0) {
            return new CobroResult(0.0, abono.getId(),
                    precio.anotar(precio.descuento() > 0
                            ? "No se descuenta saldo" : "Dentro de minutos de gracia, no se descuenta saldo"));
        }
        SaldoService.Descuento descuento = saldos.descontar(abono.getId(), precio.monto(), ticket);
        String mensaje = descuento.pendiente() <= Factura.TOLERANCIA
                ? "Descontado del saldo prepago (saldo restante: " + descuento.saldoRestante() + ")"
                : String.format("Saldo prepago insuficiente: descontado $%.2f, pendiente $%.2f",
                        descuento.descontado(), descuento.pendiente());
        return new CobroResult(precio.monto(), abono.getId(), precio.anotar(mensaje));
    }
}
