package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.subscription.repository.SuscripcionRepository;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Si un vehículo puede ocupar un punto, al entrar o al moverse. */
@Component
@RequiredArgsConstructor
class PuntosParaEntrar {

    private final TicketRepository ticketRepository;
    private final SuscripcionRepository suscripcionRepository;

    /** El punto tiene que venir bloqueado, para que dos carros a la vez no lo ocupen los dos. */
    void exigirLibre(PuntoParqueo punto, Vehiculo vehiculo) {
        if (punto.archivado()) {
            throw new BusinessException("El punto de parqueo esta archivado", "ERR_INVALID_STATE");
        }
        if (ticketRepository.existsByPuntoParqueoIdAndEstado(punto.getId(), Ticket.EN_CURSO)) {
            throw new BusinessException("El punto de parqueo ya esta ocupado por un vehiculo en curso", "ERR_POINT_OCCUPIED");
        }
        suscripcionRepository.findActivaByPuntoReservado(punto.getId())
                .filter(suscripcion -> !suscripcion.getVehiculo().getId().equals(vehiculo.getId()))
                .ifPresent(ajena -> {
                    throw new BusinessException("El punto esta reservado por la suscripcion #" + ajena.getId()
                            + " (placa " + ajena.getVehiculo().getPlaca() + ")", "ERR_PUNTO_RESERVADO_SUSCRIPCION");
                });
    }
}
