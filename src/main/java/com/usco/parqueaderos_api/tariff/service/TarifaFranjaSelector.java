package com.usco.parqueaderos_api.tariff.service;

import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.tariff.entity.TarifaFranja;
import com.usco.parqueaderos_api.tariff.repository.TarifaFranjaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** El precio de la franja que cubre una hora de entrada, si hay alguna. */
@Service
@RequiredArgsConstructor
public class TarifaFranjaSelector {

    private final TarifaFranjaRepository franjaRepository;

    /** Devuelve la primera franja activa que aplica para la hora de entrada dada. */
    @Transactional(readOnly = true)
    public Optional<TarifaFranja> seleccionar(Tarifa tarifa, LocalDateTime entrada) {
        if (tarifa == null || entrada == null) return Optional.empty();
        List<TarifaFranja> franjas = franjaRepository.findByTarifaIdAndActivaTrue(tarifa.getId());
        boolean finDeSemana = isFinDeSemana(entrada);
        LocalTime hora = entrada.toLocalTime();
        return franjas.stream()
                .filter(f -> !f.getSoloFinesDeSemana() || finDeSemana)
                .filter(f -> aplicaHora(f, hora))
                .findFirst();
    }

    private boolean isFinDeSemana(LocalDateTime dt) {
        DayOfWeek d = dt.getDayOfWeek();
        return d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY;
    }

    private boolean aplicaHora(TarifaFranja f, LocalTime h) {
        LocalTime ini = f.getHoraInicio();
        LocalTime fin = f.getHoraFin();
        if (fin.isAfter(ini)) {
            return !h.isBefore(ini) && h.isBefore(fin);
        }
        return !h.isBefore(ini) || h.isBefore(fin);
    }
}
