package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.ticket.dto.TicketDTO;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class TicketConsultaService {

    private final TicketRepository ticketRepository;
    private final TicketMapper mapper;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<TicketDTO> findAll() {
        return ticketRepository.findAll(
                        acceso.<Ticket>visiblesOMias("parqueadero", "vehiculo.persona.id", acceso::miPersonaId), Sort.by("id"))
                .stream().map(mapper::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public TicketDTO findById(Long id) {
        Ticket ticket = porId(ticketRepository, "Ticket", id);
        acceso.exigirGestionODueno(ticket.getParqueadero(), ticket.getVehiculo().idPersona());
        return mapper.toDTO(ticket);
    }
}
