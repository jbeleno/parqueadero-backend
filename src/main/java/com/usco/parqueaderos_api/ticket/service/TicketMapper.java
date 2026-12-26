package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.ticket.dto.TicketDTO;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TicketMapper {

    private final UsuarioNombreResolver nombres;

    public TicketDTO toDTO(Ticket ticket) {
        TicketDTO dto = new TicketDTO();
        dto.setId(ticket.getId());
        dto.setFechaHoraEntrada(ticket.getFechaHoraEntrada());
        dto.setFechaHoraSalida(ticket.getFechaHoraSalida());
        dto.setFechaHoraSalidaFisica(ticket.getFechaHoraSalidaFisica());
        dto.setEstado(ticket.getEstado());
        dto.setBienesDeclarados(ticket.getBienesDeclarados());
        dto.setMontoCalculado(ticket.getMontoCalculado());
        dto.setSuscripcionId(ticket.getSuscripcionId());
        dto.setParqueaderoId(ticket.getParqueadero().getId());
        dto.setParqueaderoNombre(ticket.getParqueadero().getNombre());
        dto.setVehiculoId(ticket.getVehiculo().getId());
        dto.setVehiculoPlaca(ticket.getVehiculo().getPlaca());
        dto.setPuntoParqueoId(ticket.getPuntoParqueo().getId());
        dto.setPuntoParqueoNombre(ticket.getPuntoParqueo().getNombre());
        dto.setTarifaId(ticket.getTarifa().getId());
        dto.setTarifaNombre(ticket.getTarifa().getNombre());
        dto.setCreadoPorUsuarioId(ticket.getCreadoPorUsuarioId());
        dto.setCerradoPorUsuarioId(ticket.getCerradoPorUsuarioId());
        dto.setAnuladoPorUsuarioId(ticket.getAnuladoPorUsuarioId());
        dto.setCreadoPorUsuarioNombre(nombres.nombreOf(ticket.getCreadoPorUsuarioId()));
        dto.setCerradoPorUsuarioNombre(nombres.nombreOf(ticket.getCerradoPorUsuarioId()));
        dto.setAnuladoPorUsuarioNombre(nombres.nombreOf(ticket.getAnuladoPorUsuarioId()));
        dto.setPlacaSnapshot(ticket.getPlacaSnapshot());
        dto.setDuenoNombreSnapshot(ticket.getDuenoNombreSnapshot());
        dto.setDuenoDocumentoSnapshot(ticket.getDuenoDocumentoSnapshot());
        dto.setTipoVehiculoSnapshot(ticket.getTipoVehiculoSnapshot());
        dto.setTarifaNombreSnapshot(ticket.getTarifaNombreSnapshot());
        dto.setPuntoParqueoNombreSnapshot(ticket.getPuntoParqueoNombreSnapshot());
        dto.setOperadorEntradaNombreSnapshot(ticket.getOperadorEntradaNombreSnapshot());
        dto.setOperadorSalidaNombreSnapshot(ticket.getOperadorSalidaNombreSnapshot());
        return dto;
    }
}
