package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.parking.dto.DisponibilidadDTO;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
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
    private final ParqueaderoRepository parqueaderoRepository;

    @Transactional(readOnly = true)
    public DisponibilidadDTO calcular(Long parqueaderoId) {
        if (!parqueaderoRepository.existsById(parqueaderoId)) {
            throw new ResourceNotFoundException("Parqueadero", parqueaderoId);
        }
        return calcular(List.of(parqueaderoId)).get(parqueaderoId);
    }

    /** Una entrada por parqueadero pedido, con una sola consulta. */
    @Transactional(readOnly = true)
    public Map<Long, DisponibilidadDTO> calcular(Collection<Long> parqueaderoIds) {
        if (parqueaderoIds.isEmpty()) return Map.of();
        Map<Long, DisponibilidadDTO> cupos = puntoParqueoRepository.cupos(parqueaderoIds, LocalDateTime.now()).stream()
                .map(cupo -> new DisponibilidadDTO(cupo.getParqueaderoId(), cupo.getTotal(),
                        cupo.getTotal() - cupo.getOcupados() - cupo.getReservados(), cupo.getOcupados(), cupo.getReservados()))
                .collect(Collectors.toMap(DisponibilidadDTO::getParqueaderoId, Function.identity()));
        parqueaderoIds.forEach(id -> cupos.putIfAbsent(id, new DisponibilidadDTO(id, 0, 0, 0, 0)));
        return cupos;
    }
}
