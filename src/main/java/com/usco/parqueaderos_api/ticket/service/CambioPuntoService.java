package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.ticket.dto.TicketDTO;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.event.TicketPuntoCambiadoEvent;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Corrige dónde está parqueado un vehículo, por ejemplo cuando la cámara le asignó otro punto. */
@Service
@RequiredArgsConstructor
public class CambioPuntoService {

    private final TicketRepository ticketRepository;
    private final PuntoParqueoRepository puntoParqueoRepository;
    private final ApplicationEventPublisher eventos;
    private final TicketMapper mapper;
    private final ControlAcceso acceso;

    @Transactional
    @Auditable(tabla = "ticket", accion = "CAMBIAR_PUNTO")
    public TicketDTO cambiar(Long ticketId, Long nuevoPuntoId) {
        acceso.exigirOperador();
        if (nuevoPuntoId == null) throw new BusinessException("puntoParqueoId es obligatorio", "ERR_MISSING_FIELDS");
        Ticket ticket = ticketRepository.findByIdForUpdate(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        acceso.exigirGestion(ticket.getParqueadero());
        if (!ticket.enCurso()) {
            throw new BusinessException("Solo se puede mover un ticket EN_CURSO. Estado actual: " + ticket.getEstado(),
                    "ERR_INVALID_TRANSITION");
        }
        Long anterior = ticket.getPuntoParqueo().getId();
        if (nuevoPuntoId.equals(anterior)) return mapper.toDTO(ticket);

        ticket.setPuntoParqueo(libre(nuevoPuntoId, ticket.getParqueadero()));
        eventos.publishEvent(new TicketPuntoCambiadoEvent(
                this, ticketId, ticket.getParqueadero().getId(), anterior, nuevoPuntoId));
        return mapper.toDTO(ticket);
    }

    private PuntoParqueo libre(Long id, Parqueadero parqueadero) {
        PuntoParqueo punto = puntoParqueoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("PuntoParqueo", id));
        if (!parqueadero.getId().equals(punto.parqueadero().getId())) {
            throw new BusinessException("El punto destino debe pertenecer al mismo parqueadero del ticket", "ERR_INVALID_STATE");
        }
        if ("ARCHIVADO".equals(punto.getEstado().getNombre())) {
            throw new BusinessException("El punto destino esta archivado", "ERR_INVALID_STATE");
        }
        if (ticketRepository.existsByPuntoParqueoIdAndEstado(id, Ticket.EN_CURSO)) {
            throw new BusinessException("El punto destino ya esta ocupado por otro vehiculo", "ERR_POINT_OCCUPIED");
        }
        return punto;
    }
}
