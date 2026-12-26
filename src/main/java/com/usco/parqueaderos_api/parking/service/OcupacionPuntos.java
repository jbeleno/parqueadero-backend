package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.subscription.repository.SuscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Estado de cada punto ahora mismo, con tres consultas para todos los que se pidan. */
@Component
@RequiredArgsConstructor
public class OcupacionPuntos {

    private final PuntoParqueoRepository puntoParqueoRepository;
    private final SuscripcionRepository suscripcionRepository;

    public enum Estado {
        OCUPADO("occupied"), RESERVADO("reserved"), DISPONIBLE("free");

        private final String paraElCliente;

        Estado(String paraElCliente) {
            this.paraElCliente = paraElCliente;
        }

        public String paraElCliente() {
            return paraElCliente;
        }
    }

    /** Un ticket en curso manda sobre una reserva o una suscripción con punto fijo. */
    public Map<Long, Estado> de(Collection<Long> puntoIds) {
        if (puntoIds.isEmpty()) return Map.of();
        Set<Long> ocupados = puntoParqueoRepository.idsOcupadosEntre(puntoIds);
        Set<Long> reservados = puntoParqueoRepository.idsReservadosEntre(puntoIds, LocalDateTime.now());
        Set<Long> deSuscripcion = suscripcionRepository.idsReservadosPorSuscripcionEntre(puntoIds);
        Map<Long, Estado> estados = new HashMap<>();
        for (Long id : puntoIds) {
            estados.put(id, ocupados.contains(id) ? Estado.OCUPADO
                    : reservados.contains(id) || deSuscripcion.contains(id) ? Estado.RESERVADO
                    : Estado.DISPONIBLE);
        }
        return estados;
    }
}
