package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.convenio.entity.ValidacionCompra;
import com.usco.parqueaderos_api.convenio.repository.ValidacionCompraRepository;
import com.usco.parqueaderos_api.convenio.service.ConvenioDescuentoCalculator;
import com.usco.parqueaderos_api.tariff.service.TarifaCalculatorService;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

/** Lo que cuesta una estadía, en pesos enteros: la tarifa menos el descuento del convenio, si se validó una compra. */
@Component
@RequiredArgsConstructor
public class PrecioTicket {

    private final TarifaCalculatorService tarifas;
    private final ConvenioDescuentoCalculator descuentos;
    private final ValidacionCompraRepository validaciones;

    public record Precio(double monto, double descuento) {

        public String anotar(String mensaje) {
            return descuento > 0 ? mensaje + " (descuento convenio: -" + descuento + ")" : mensaje;
        }
    }

    public Precio calcular(Ticket ticket, LocalDateTime salida) {
        double tarifa = tarifas.calcular(ticket, salida);
        if (tarifa <= 0) return new Precio(0.0, 0.0);
        double descuento = validaciones.findFirstByTicketIdOrderByFechaAplicacionDesc(ticket.getId())
                .map(validacion -> descontar(validacion, tarifa, ticket, salida)).orElse(0.0);
        return new Precio(Math.round(Math.max(0.0, tarifa - descuento)), descuento);
    }

    private double descontar(ValidacionCompra validacion, double tarifa, Ticket ticket, LocalDateTime salida) {
        long minutos = Math.max(0, Duration.between(ticket.getFechaHoraEntrada(), salida).toMinutes());
        double descuento = descuentos.aplicar(validacion.getConvenio(), tarifa, validacion.getMontoCompra(), minutos);
        if (descuento > 0) validacion.setDescuentoAplicado(descuento);
        return descuento;
    }
}
