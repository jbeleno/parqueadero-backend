package com.usco.parqueaderos_api.convenio.service;

import com.usco.parqueaderos_api.convenio.entity.Convenio;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Cuánto se paga tras el convenio. Sin efecto si está inactivo, fuera de fechas o la compra no llega al mínimo.
 * Los minutos gratis rebajan en proporción al tiempo que duró la estadía.
 */
@Component
public class ConvenioDescuentoCalculator {

    public double aplicar(Convenio convenio, double montoBase, double montoCompra, long totalMinutos) {
        if (!descuenta(convenio, montoCompra)) return 0.0;
        String tipo = convenio.getTipoDescuento() != null
                ? convenio.getTipoDescuento().toUpperCase() : "";
        return switch (tipo) {
            case "MONTO_FIJO" -> Math.min(montoBase,
                    convenio.getValorDescuento() != null ? convenio.getValorDescuento() : 0.0);
            case "PORCENTAJE" -> {
                double pct = convenio.getPorcentajeDescuento() != null
                        ? convenio.getPorcentajeDescuento() : 0.0;
                yield Math.min(montoBase, montoBase * pct / 100.0);
            }
            case "MINUTOS_GRATIS" -> {
                int min = convenio.getMinutosGratis() != null ? convenio.getMinutosGratis() : 0;
                if (totalMinutos <= 0) yield 0.0;
                if (totalMinutos <= min) yield montoBase;
                yield montoBase * ((double) min / totalMinutos);
            }
            default -> 0.0;
        };
    }

    public boolean descuenta(Convenio convenio, double montoCompra) {
        return convenio != null && Boolean.TRUE.equals(convenio.getActivo()) && estaVigente(convenio, LocalDateTime.now())
                && (convenio.getMontoMinimoCompra() == null || montoCompra >= convenio.getMontoMinimoCompra());
    }

    private boolean estaVigente(Convenio c, LocalDateTime ahora) {
        if (c.getFechaInicioVigencia() != null && ahora.isBefore(c.getFechaInicioVigencia())) return false;
        if (c.getFechaFinVigencia() != null && ahora.isAfter(c.getFechaFinVigencia())) return false;
        return true;
    }
}
