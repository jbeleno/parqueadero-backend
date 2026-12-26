package com.usco.parqueaderos_api.notification.service;

import com.usco.parqueaderos_api.notification.dto.NotificacionDTO;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.parking.service.DisponibilidadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/** Avisa en vivo de cómo quedan los puntos y el cupo de un parqueadero. */
@Slf4j
@Service
@RequiredArgsConstructor
public class OcupacionNotificador {

    public static final String LIBRE = "free";
    public static final String OCUPADO = "occupied";
    public static final String RESERVADO = "reserved";

    private final NotificationService notificaciones;
    private final DisponibilidadService disponibilidadService;
    private final PuntoParqueoRepository puntoParqueoRepository;

    public void puntoCambia(Long parqueaderoId, Long puntoId, String estado, Long ticketId) {
        if (puntoId == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("puntoParqueoId", puntoId.toString());
        puntoParqueoRepository.findById(puntoId).map(PuntoParqueo::getSubSeccion)
                .ifPresent(subSeccion -> data.put("subseccionId", subSeccion.getId().toString()));
        data.put("estado", estado);
        if (ticketId != null) data.put("ticketId", ticketId);
        notificaciones.notificarParqueadero(parqueaderoId, NotificacionDTO.builder()
                .tipo("SPOT_STATUS_CHANGE")
                .parqueaderoId(parqueaderoId)
                .data(data)
                .build());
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
