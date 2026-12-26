package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.parking.entity.TipoCamara;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara.Accion;
import com.usco.parqueaderos_api.vehicle.entity.Placa;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

/** Convierte la placa que leyó una cámara en una entrada o una salida. Nunca lanza: el error va en el resultado. */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlacaDetectadaService {

    private static final int INTENTOS = 3;

    private final ParqueaderoRepository parqueaderoRepository;
    private final EntradaAutomatica entrada;
    private final SalidaAutomatica salida;

    public ResultadoCamara procesar(Long parqueaderoId, TipoCamara tipo, String leida) {
        String placa = Placa.normalizar(leida);
        if (tipo != TipoCamara.ENTRADA && tipo != TipoCamara.SALIDA) {
            return ResultadoCamara.sinTicket(Accion.SOLO_DETECCION, "Camara de seguridad — sin accion");
        }
        if (!parqueaderoRepository.existsById(parqueaderoId)) {
            log.warn("Parqueadero {} no existe para placa {}", parqueaderoId, placa);
            return ResultadoCamara.sinTicket(Accion.ERROR, "Parqueadero no encontrado");
        }
        return tipo == TipoCamara.SALIDA
                ? sinLanzar(parqueaderoId, placa, () -> salida.registrar(parqueaderoId, placa), 1)
                : sinLanzar(parqueaderoId, placa, () -> entrada.registrar(parqueaderoId, placa), INTENTOS);
    }

    /** Si otra entrada se adelantó, repite la operación entera en otra transacción: ya verá lo que dejó la primera. */
    private ResultadoCamara sinLanzar(Long parqueaderoId, String placa, Supplier<ResultadoCamara> operacion, int intentos) {
        try {
            return operacion.get();
        } catch (DataIntegrityViolationException | BusinessException e) {
            if (intentos > 1) return sinLanzar(parqueaderoId, placa, operacion, intentos - 1);
            return fallo(parqueaderoId, placa, e);
        } catch (RuntimeException e) {
            return fallo(parqueaderoId, placa, e);
        }
    }

    private static ResultadoCamara fallo(Long parqueaderoId, String placa, RuntimeException e) {
        log.error("No se pudo procesar la placa {} en el parqueadero {}", placa, parqueaderoId, e);
        return ResultadoCamara.sinTicket(Accion.ERROR, e.getMessage());
    }
}
