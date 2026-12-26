package com.usco.parqueaderos_api.billing.service;

import com.usco.parqueaderos_api.billing.dto.FacturaDTO;
import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FacturaMapper {

    private final UsuarioNombreResolver nombres;

    public FacturaDTO completa(Factura factura) {
        FacturaDTO dto = resumen(factura);
        dto.setBaseImponible(factura.getBaseImponible());
        dto.setIvaMonto(factura.getIvaMonto());
        dto.setIvaPorcentaje(factura.getIvaPorcentaje());
        dto.setOrigen(factura.getOrigen());
        dto.setNumeroFactura(factura.numero());
        if (factura.getResolucionDian() != null) {
            dto.setResolucionDianId(factura.getResolucionDian().getId());
            dto.setResolucionDianNumero(factura.getResolucionDian().getNumeroResolucion());
        }
        dto.setEmitidoPorUsuarioId(factura.getEmitidoPorUsuarioId());
        dto.setEmitidoPorUsuarioNombre(nombres.nombreOf(factura.getEmitidoPorUsuarioId()));
        dto.setClienteNombreSnapshot(factura.getClienteNombreSnapshot());
        dto.setClienteDocumentoSnapshot(factura.getClienteDocumentoSnapshot());
        dto.setPlacaSnapshot(factura.getPlacaSnapshot());
        dto.setEmitidoPorNombreSnapshot(factura.getEmitidoPorNombreSnapshot());
        return dto;
    }

    /** Lo que se enseña de cada factura dentro de una deuda. */
    public FacturaDTO resumen(Factura factura) {
        FacturaDTO dto = new FacturaDTO();
        dto.setId(factura.getId());
        dto.setFechaHora(factura.getFechaHora());
        dto.setValorTotal(factura.getValorTotal());
        dto.setEstado(factura.getEstado());
        dto.setTicketId(factura.getTicket().getId());
        dto.setParqueaderoId(factura.getParqueadero().getId());
        dto.setParqueaderoNombre(factura.getParqueadero().getNombre());
        dto.setVehiculoId(factura.getVehiculo().getId());
        dto.setVehiculoPlaca(factura.getVehiculo().getPlaca());
        return dto;
    }
}
