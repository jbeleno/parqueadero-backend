package com.usco.parqueaderos_api.report.service;

import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Cierra cada noche el día que acaba de terminar. Si un parqueadero falla, los demás se cierran igual. */
@Slf4j
@Component
@RequiredArgsConstructor
public class CierreDiaJob {

    /** Tanto si corre pasada la medianoche como justo antes, el día a cerrar es el de unas horas atrás. */
    private static final int HORAS_ATRAS = 6;

    private final ParqueaderoRepository parqueaderos;
    private final CierreDiaService cierres;

    @Scheduled(cron = "${app.cierre-dia.cron:0 5 0 * * *}")
    public void cerrarElDia() {
        cerrar(LocalDateTime.now().minusHours(HORAS_ATRAS).toLocalDate());
    }

    public void cerrar(LocalDate dia) {
        List<Long> enUso = parqueaderos.findIdsNoArchivados();
        log.info("Cierre del {} para {} parqueaderos", dia, enUso.size());
        for (Long id : enUso) {
            try {
                cierres.cerrarAutomatico(id, dia);
            } catch (RuntimeException e) {
                log.error("No se pudo cerrar el {} del parqueadero {}", dia, id, e);
            }
        }
    }
}
