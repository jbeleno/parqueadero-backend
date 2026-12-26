package com.usco.parqueaderos_api.ticket.service.strategy;

import com.usco.parqueaderos_api.subscription.entity.EstadoSuscripcion;
import com.usco.parqueaderos_api.subscription.entity.Suscripcion;
import com.usco.parqueaderos_api.subscription.repository.SuscripcionRepository;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

/** Una mensualidad o un pase de día vigentes al salir cubren el ticket entero. */
@Component
@Order(1)
@RequiredArgsConstructor
public class SuscripcionVigenteCobroStrategy implements CobroStrategy {

    private final SuscripcionRepository suscripcionRepository;

    @Override
    public Optional<CobroResult> intentarCobrar(Ticket ticket, LocalDateTime salida) {
        return suscripcionRepository.findByVehiculoIdAndParqueaderoIdAndEstadoOrderByTipoAsc(
                        ticket.getVehiculo().getId(), ticket.getParqueadero().getId(), EstadoSuscripcion.ACTIVA).stream()
                .filter(suscripcion -> !salida.isAfter(suscripcion.getFechaFin()))
                .flatMap(suscripcion -> cobertura(suscripcion).stream())
                .findFirst();
    }

    private static Optional<CobroResult> cobertura(Suscripcion suscripcion) {
        String cubre = switch (suscripcion.getTipo()) {
            case MENSUAL -> "mensualidad";
            case PASE_DIA -> "pase de dia";
            case ABONO_PREPAGO -> null;
        };
        return Optional.ofNullable(cubre).map(nombre -> new CobroResult(0.0, suscripcion.getId(),
                "Cubierto por " + nombre + " (suscripcion #" + suscripcion.getId() + ")"));
    }
}
