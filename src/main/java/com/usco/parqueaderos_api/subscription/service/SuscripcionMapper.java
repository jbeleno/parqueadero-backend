package com.usco.parqueaderos_api.subscription.service;

import com.usco.parqueaderos_api.subscription.dto.MovimientoSaldoDTO;
import com.usco.parqueaderos_api.subscription.dto.SuscripcionDTO;
import com.usco.parqueaderos_api.subscription.entity.MovimientoSaldo;
import com.usco.parqueaderos_api.subscription.entity.Suscripcion;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SuscripcionMapper {

    private final UsuarioNombreResolver nombres;

    public SuscripcionDTO completa(Suscripcion suscripcion) {
        SuscripcionDTO dto = resumen(suscripcion);
        dto.setTarifaId(suscripcion.getTarifa().getId());
        dto.setFechaCreacion(suscripcion.getFechaCreacion());
        if (suscripcion.getPuntoParqueoReservado() != null) {
            dto.setPuntoParqueoReservadoId(suscripcion.getPuntoParqueoReservado().getId());
            dto.setPuntoParqueoReservadoNombre(suscripcion.getPuntoParqueoReservado().getNombre());
        }
        dto.setCreadoPorUsuarioId(suscripcion.getCreadoPorUsuarioId());
        dto.setCreadoPorUsuarioNombre(nombres.nombreOf(suscripcion.getCreadoPorUsuarioId()));
        dto.setCanceladoPorUsuarioId(suscripcion.getCanceladoPorUsuarioId());
        dto.setCanceladoPorUsuarioNombre(nombres.nombreOf(suscripcion.getCanceladoPorUsuarioId()));
        dto.setCanceladoEn(suscripcion.getCanceladoEn());
        return dto;
    }

    /** Lo que responde una recarga: el abono y cómo quedó, sin quién lo creó ni con qué tarifa. */
    public SuscripcionDTO resumen(Suscripcion suscripcion) {
        return SuscripcionDTO.builder()
                .id(suscripcion.getId())
                .vehiculoId(suscripcion.getVehiculo().getId())
                .vehiculoPlaca(suscripcion.getVehiculo().getPlaca())
                .parqueaderoId(suscripcion.getParqueadero().getId())
                .parqueaderoNombre(suscripcion.getParqueadero().getNombre())
                .tipo(suscripcion.getTipo())
                .estado(suscripcion.getEstado())
                .fechaInicio(suscripcion.getFechaInicio())
                .fechaFin(suscripcion.getFechaFin())
                .montoPagado(suscripcion.getMontoPagado())
                .saldoRestante(suscripcion.getSaldoRestante())
                .build();
    }

    public MovimientoSaldoDTO movimiento(MovimientoSaldo movimiento) {
        return MovimientoSaldoDTO.builder()
                .id(movimiento.getId())
                .suscripcionId(movimiento.getSuscripcion().getId())
                .monto(movimiento.getMonto())
                .ticketId(movimiento.getTicket() == null ? null : movimiento.getTicket().getId())
                .pagoId(movimiento.getPago() == null ? null : movimiento.getPago().getId())
                .saldoResultante(movimiento.getSaldoResultante())
                .tipo(movimiento.getTipo())
                .motivo(movimiento.getMotivo())
                .fecha(movimiento.getFecha())
                .registradoPorUsuarioId(movimiento.getRegistradoPorUsuarioId())
                .registradoPorUsuarioNombre(nombres.nombreOf(movimiento.getRegistradoPorUsuarioId()))
                .build();
    }
}
