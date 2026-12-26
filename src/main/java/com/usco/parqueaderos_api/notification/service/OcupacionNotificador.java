package com.usco.parqueaderos_api.notification.service;

import com.usco.parqueaderos_api.notification.dto.NotificacionDTO;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.parking.service.DisponibilidadService;
import com.usco.parqueaderos_api.parking.service.OcupacionPuntos;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Avisa en vivo de cómo quedan los puntos y el cupo de un parqueadero. */
@Slf4j
@Service
@RequiredArgsConstructor
public class OcupacionNotificador {

    private final NotificationService notificaciones;
    private final DisponibilidadService disponibilidadService;
    private final OcupacionPuntos ocupacion;
    private final PuntoParqueoRepository puntoParqueoRepository;

    /** Manda cómo está el punto ahora: al irse un carro puede seguir reservado, y al cancelar una reserva, ocupado. */
    public void puntoCambia(Long parqueaderoId, Long puntoId, Long ticketId) {
        if (puntoId == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("puntoParqueoId", puntoId.toString());
        puntoParqueoRepository.findById(puntoId).map(PuntoParqueo::getSubSeccion)
                .ifPresent(subSeccion -> data.put("subseccionId", subSeccion.getId().toString()));
        data.put("estado", estado(puntoId).paraElCliente());
        if (ticketId != null) data.put("ticketId", ticketId);
        notificaciones.notificarParqueadero(parqueaderoId, NotificacionDTO.builder()
                .tipo("SPOT_STATUS_CHANGE")
                .parqueaderoId(parqueaderoId)
                .data(data)
                .build());
    }

    public OcupacionPuntos.Estado estado(Long puntoId) {
        return ocupacion.de(List.of(puntoId)).get(puntoId);
    }

    public void cupoCambia(Long parqueaderoId) {
        notificaciones.notificarParqueadero(parqueaderoId, NotificacionDTO.builder()
                .tipo("OCUPACION_ACTUALIZADA")
                .mensaje("Disponibilidad del parqueadero actualizada")
                .parqueaderoId(parqueaderoId)
                .data(disponibilidadService.calcular(parqueaderoId))
                .build());
    }
}
