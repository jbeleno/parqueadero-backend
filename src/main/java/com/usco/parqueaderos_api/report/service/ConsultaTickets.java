package com.usco.parqueaderos_api.report.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Agregados sobre los tickets que entraron en un rango de días, con el último día incluido entero. */
@Component
@RequiredArgsConstructor
class ConsultaTickets {

    private final EntityManager em;

    /** @param sql con {@code :parqueadero}, {@code :desde} (incluido) y {@code :hasta} (excluido) */
    @SuppressWarnings("unchecked")
    List<Object[]> filas(String sql, Long parqueaderoId, LocalDate desde, LocalDate hasta, Map<String, ?> extras) {
        Query consulta = em.createNativeQuery(sql)
                .setParameter("parqueadero", parqueaderoId)
                .setParameter("desde", desde.atStartOfDay())
                .setParameter("hasta", hasta.plusDays(1).atStartOfDay());
        extras.forEach(consulta::setParameter);
        return consulta.getResultList();
    }

    Object[] fila(String sql, Long parqueaderoId, LocalDate desde, LocalDate hasta) {
        return filas(sql, parqueaderoId, desde, hasta, Map.of()).getFirst();
    }

    static double decimal(Object valor) {
        return valor instanceof Number numero ? numero.doubleValue() : 0.0;
    }

    static long entero(Object valor) {
        return valor instanceof Number numero ? numero.longValue() : 0L;
    }

    static double dosDecimales(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
