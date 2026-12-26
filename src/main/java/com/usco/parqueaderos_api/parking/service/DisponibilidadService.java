package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.common.dto.Conteo;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.parking.dto.DisponibilidadDTO;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.reservation.repository.ReservaRepository;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DisponibilidadService {

    private final PuntoParqueoRepository puntoParqueoRepository;
    private final TicketRepository ticketRepository;
    private final ReservaRepository reservaRepository;
    private final ParqueaderoRepository parqueaderoRepository;

    @Transactional(readOnly = true)
    public DisponibilidadDTO calcular(Long parqueaderoId) {
        if (!parqueaderoRepository.existsById(parqueaderoId)) {
            throw new ResourceNotFoundException("Parqueadero", parqueaderoId);
        }
        return calcular(List.of(parqueaderoId)).get(parqueaderoId);
    }

    /** Una entrada por parqueadero pedido, con tres consultas en total. */
    @Transactional(readOnly = true)
    public Map<Long, DisponibilidadDTO> calcular(Collection<Long> parqueaderoIds) {
        if (parqueaderoIds.isEmpty()) return Map.of();
        Map<Long, Long> total = Conteo.porId(puntoParqueoRepository.contarPorParqueadero(parqueaderoIds));
        Map<Long, Long> ocupados = Conteo.porId(ticketRepository.contarEnCursoPorParqueadero(parqueaderoIds));
        Map<Long, Long> reservados = Conteo.porId(
                reservaRepository.contarVigentesPorParqueadero(parqueaderoIds, LocalDateTime.now()));
        return parqueaderoIds.stream().distinct().collect(Collectors.toMap(Function.identity(), id -> {
            long puntos = total.getOrDefault(id, 0L);
            long conTicket = ocupados.getOrDefault(id, 0L);
            long conReserva = reservados.getOrDefault(id, 0L);
            return new DisponibilidadDTO(id, puntos, Math.max(0L, puntos - conTicket - conReserva), conTicket, conReserva);
        }));
    }
}
