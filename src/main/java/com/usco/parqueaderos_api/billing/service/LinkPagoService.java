package com.usco.parqueaderos_api.billing.service;

import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.billing.repository.PagoRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

/** Enlace de pago de mentira, para montar la pantalla: inventa la referencia y la URL y no cobra nada. */
@Service
@RequiredArgsConstructor
public class LinkPagoService {

    private final FacturaService facturas;
    private final PagoRepository pagos;

    @Value("${app.pago.base-url:https://stub.pagos.local/checkout}")
    private String baseUrlStub;

    @Transactional(readOnly = true)
    public LinkPagoResponse generar(Long facturaId, double monto) {
        Factura factura = facturas.legible(facturaId);
        if (!Factura.PENDIENTE.equals(factura.getEstado())) {
            throw new BusinessException("La factura no requiere pago (estado=" + factura.getEstado() + ")",
                    "ERR_INVOICE_NOT_PAYABLE");
        }
        if (monto <= 0) throw new BusinessException("monto > 0 obligatorio", "ERR_INVALID_AMOUNT");
        double pendiente = factura.getValorTotal() - pagos.sumarCompletados(facturaId);
        if (monto > pendiente + Factura.TOLERANCIA) {
            throw new BusinessException("monto " + monto + " excede lo que falta por pagar " + pendiente, "ERR_INVALID_AMOUNT");
        }
        String referencia = "PARQ-" + facturaId + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        return new LinkPagoResponse(referencia, baseUrlStub + "?ref=" + referencia + "&monto=" + monto,
                "STUB", "Integrar proveedor real (Wompi/PSE) en webhook");
    }

    @Data
    public static class LinkPagoRequest {
        @NotNull(message = "facturaId es obligatorio")
        private Long facturaId;
        @NotNull(message = "monto es obligatorio")
        private Double monto;
    }

    public record LinkPagoResponse(String referencia, String urlPago, String proveedor, String nota) {}
}
