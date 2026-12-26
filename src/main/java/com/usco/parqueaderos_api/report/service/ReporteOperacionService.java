package com.usco.parqueaderos_api.report.service;

import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.report.dto.DuracionEstadiaDTO;
import com.usco.parqueaderos_api.report.dto.OcupacionHoraDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.usco.parqueaderos_api.report.service.ConsultaTickets.decimal;
import static com.usco.parqueaderos_api.report.service.ConsultaTickets.entero;

/** Cuánto se quedan los vehículos y a qué hora llegan. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReporteOperacionService {

    private static final String DURACION = """
            SELECT percentile_cont(0.50) WITHIN GROUP (ORDER BY minutos),
                   percentile_cont(0.75) WITHIN GROUP (ORDER BY minutos),
                   percentile_cont(0.95) WITHIN GROUP (ORDER BY minutos),
                   AVG(minutos), COUNT(*)
              FROM (SELECT EXTRACT(EPOCH FROM (fecha_hora_salida - fecha_hora_entrada)) / 60 AS minutos
                      FROM ticket
                     WHERE parqueadero_id = :parqueadero AND estado = 'CERRADO' AND fecha_hora_salida IS NOT NULL
                       AND fecha_hora_entrada >= :desde AND fecha_hora_entrada < :hasta) estadias
            """;
    private static final String ENTRADAS_POR_HORA = """
            SELECT EXTRACT(HOUR FROM fecha_hora_entrada) AS hora, COUNT(*)
              FROM ticket
             WHERE parqueadero_id = :parqueadero
               AND fecha_hora_entrada >= :desde AND fecha_hora_entrada < :hasta
             GROUP BY hora ORDER BY hora
            """;

    private final AccesoReportes acceso;
    private final ConsultaTickets tickets;

    public DuracionEstadiaDTO duracionEstadia(Long parqueaderoId, LocalDate desde, LocalDate hasta) {
        acceso.exigir(parqueaderoId);
        Object[] f = tickets.fila(DURACION, parqueaderoId, desde, hasta);
        return new DuracionEstadiaDTO(parqueaderoId, desde, hasta,
                decimal(f[0]), decimal(f[1]), decimal(f[2]), decimal(f[3]), entero(f[4]));
    }

    public List<OcupacionHoraDTO> ocupacionHoraria(Long parqueaderoId, LocalDate fecha) {
        Parqueadero parqueadero = acceso.exigir(parqueaderoId);
        Integer puntos = parqueadero.getNumeroPuntosParqueo();
        int capacidad = puntos == null ? 0 : puntos;
        return tickets.filas(ENTRADAS_POR_HORA, parqueaderoId, fecha, fecha, Map.of()).stream()
                .map(f -> new OcupacionHoraDTO((int) entero(f[0]), entero(f[1]),
                        capacidad > 0 ? Math.min(1.0, (double) entero(f[1]) / capacidad) : 0.0))
                .toList();
    }
}
