package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.function.Supplier;

/** Un punto con un carro dentro no se archiva: saldría del plano sin que el carro haya salido del parqueadero. */
@Component
@RequiredArgsConstructor
public class ArchivadoSinCarros {

    private final TicketRepository ticketRepository;

    /** Se mira después del cambio, con los puntos ya bloqueados por él. Lo que ya estaba así no lo impide. */
    public <T> T exigir(Long parqueaderoId, Supplier<T> cambio) {
        Set<Long> deAntes = ticketRepository.idsEnPuntosArchivados(parqueaderoId);
        T resultado = cambio.get();
        if (!deAntes.containsAll(ticketRepository.idsEnPuntosArchivados(parqueaderoId))) {
            throw new BusinessException("Hay un vehiculo dentro de un punto que se quiere archivar", "ERR_POINT_OCCUPIED");
        }
        return resultado;
    }

    public void exigir(Long parqueaderoId, Runnable cambio) {
        exigir(parqueaderoId, () -> {
            cambio.run();
            return null;
        });
    }
}
