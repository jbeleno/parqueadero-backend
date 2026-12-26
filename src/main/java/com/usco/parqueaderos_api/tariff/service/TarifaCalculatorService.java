package com.usco.parqueaderos_api.tariff.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.tariff.entity.TarifaFranja;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

/** Lo que cuesta una estadía, con el reloj del servidor. El precio nunca lo dice quien pregunta. */
@Service
@RequiredArgsConstructor
public class TarifaCalculatorService {

    private final TarifaFranjaSelector franjas;

    /**
     * Gratis dentro de la gracia; el mínimo mientras alcance; después, el mínimo más el excedente o, si la tarifa lo
     * reemplaza, la tarifa normal completa. Manda la copia de la tarifa que se guardó al entrar.
     */
    public double calcular(Ticket ticket, LocalDateTime salida) {
        exigir(ticket != null, "Ticket nulo en calculo de tarifa", "ERR_TICKET_NULL");
        Tarifa tarifa = ticket.getTarifa();
        exigir(tarifa != null, "El ticket no tiene tarifa asociada", "ERR_NO_TARIFA");
        exigir(ticket.getFechaHoraEntrada() != null, "El ticket no tiene fecha de entrada", "ERR_NO_ENTRADA");
        exigir(salida != null, "Fecha de salida nula en calculo", "ERR_NO_SALIDA");

        long minutos = Math.max(0, Duration.between(ticket.getFechaHoraEntrada(), salida).toMinutes());
        int gracia = primero(ticket.getTarifaGraciaSnapshot(), tarifa.getMinutosGracia(), 0);
        int cubiertos = primero(ticket.getTarifaCubreSnapshot(), tarifa.getMinutosCubiertosPorMinimo(), 0);
        double minimo = primero(ticket.getTarifaMinimoSnapshot(), tarifa.getValorMinimo(), 0.0);
        if (minutos <= gracia) return 0;
        if (minutos <= cubiertos) return minimo;

        UnidadTarifa unidad = UnidadTarifa.de(primero(ticket.getTarifaUnidadSnapshot(), tarifa.getUnidad(), null));
        double valor = franjas.seleccionar(tarifa, ticket.getFechaHoraEntrada()).map(TarifaFranja::getValor)
                .orElseGet(() -> primero(ticket.getTarifaValorSnapshot(), tarifa.getValor(), null));
        long cobrables = minutos - gracia;
        double total = Boolean.TRUE.equals(tarifa.getValorMinimoReemplaza())
                ? unidad.cobrar(valor, cobrables, tarifa.getMinutosFraccion())
                : minimo + unidad.cobrar(valor, minutos - cubiertos, tarifa.getMinutosFraccion());
        return Math.min(total, topeLegal(tarifa.getParqueadero(), cobrables));
    }

    /** Saca la base y el IVA de un total que ya lo lleva dentro. */
    public BreakdownIva desagregarIva(Tarifa tarifa, double total) {
        double porcentaje = primero(tarifa.getIvaPorcentaje(), null, 0.0);
        if (!Boolean.TRUE.equals(tarifa.getAplicaIva()) || porcentaje <= 0) return new BreakdownIva(total, 0, total);
        double base = total / (1 + porcentaje / 100);
        return new BreakdownIva(base, total - base, total);
    }

    public record BreakdownIva(double base, double iva, double total) {}

    private static double topeLegal(Parqueadero parqueadero, long minutos) {
        return parqueadero == null || parqueadero.getTarifaMaximaPorMinuto() == null
                ? Double.MAX_VALUE : parqueadero.getTarifaMaximaPorMinuto() * minutos;
    }

    private static <T> T primero(T guardado, T actual, T otro) {
        return guardado != null ? guardado : actual != null ? actual : otro;
    }

    private static void exigir(boolean seCumple, String mensaje, String codigo) {
        if (!seCumple) throw new BusinessException(mensaje, codigo);
    }
}
