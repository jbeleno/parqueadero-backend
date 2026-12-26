package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.ticket.dto.TicketDTO;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;
import static com.usco.parqueaderos_api.common.util.Filtro.siViene;

@Service
@RequiredArgsConstructor
public class TicketConsultaService {

    private final TicketRepository ticketRepository;
    private final TicketMapper mapper;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public Page<TicketDTO> findAll(Long parqueaderoId, String estado, Pageable pagina) {
        return ticketRepository.findAll(
                acceso.<Ticket>visiblesOMias("parqueadero", "vehiculo.persona.id", acceso::miPersonaId)
                        .and(siViene("parqueadero.id", parqueaderoId)).and(siViene("estado", estado)), pagina)
                .map(mapper::toDTO);
    }

    @Transactional(readOnly = true)
    public TicketDTO findById(Long id) {
        return mapper.toDTO(legible(id));
    }

    Ticket legible(Long id) {
        Ticket ticket = porId(ticketRepository, "Ticket", id);
        acceso.exigirGestionODueno(ticket.getParqueadero(), ticket.getVehiculo().idPersona());
        return ticket;
    }
}
