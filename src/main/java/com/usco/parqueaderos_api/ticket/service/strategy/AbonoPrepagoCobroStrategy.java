package com.usco.parqueaderos_api.ticket.service.strategy;

import com.usco.parqueaderos_api.subscription.entity.Suscripcion;
import com.usco.parqueaderos_api.subscription.repository.SuscripcionRepository;
import com.usco.parqueaderos_api.subscription.service.SaldoService;
import com.usco.parqueaderos_api.tariff.service.TarifaCalculatorService;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Si el vehiculo tiene Suscripcion ABONO_PREPAGO activa, calcula la tarifa
 * normal y descuenta del saldo. Si el saldo no alcanza, descuenta lo que
 * pueda y deja factura pendiente por la diferencia.
 */
@Component
@Order(3)
@RequiredArgsConstructor
public class AbonoPrepagoCobroStrategy implements CobroStrategy {

    private static final double CERO = 0.0001;

    private final SuscripcionRepository suscripcionRepo;
    private final SaldoService saldoService;
    private final TarifaCalculatorService tarifaCalculator;

    @Override
    public Optional<CobroResult> intentarCobrar(Ticket ticket, LocalDateTime salida) {
        return suscripcionRepo.findAbonoActivoForUpdate(ticket.getVehiculo().getId(), ticket.getParqueadero().getId())
                .map(abono -> cobrar(abono, ticket, tarifaCalculator.calcular(ticket, salida)));
    }

    private CobroResult cobrar(Suscripcion abono, Ticket ticket, double monto) {
        if (monto <= 0) {
            return new CobroResult(0.0, abono.getId(), false, "Dentro de minutos de gracia, no se descuenta saldo");
        }
        SaldoService.Descuento descuento = saldoService.descontar(abono.getId(), monto, ticket);
        if (descuento.pendiente() <= CERO) {
            return new CobroResult(descuento.descontado(), abono.getId(), false,
                    "Descontado del saldo prepago (saldo restante: " + descuento.saldoRestante() + ")");
        }
        return new CobroResult(monto, abono.getId(), true, String.format(
                "Saldo prepago insuficiente: descontado $%.2f, pendiente $%.2f",
                descuento.descontado(), descuento.pendiente()));
    }
}
