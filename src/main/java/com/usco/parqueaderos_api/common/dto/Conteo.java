package com.usco.parqueaderos_api.common.dto;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Fila de una consulta «cuántos hay de cada uno». */
public record Conteo(Long id, Long cantidad) {

    public static Map<Long, Long> porId(List<Conteo> filas) {
        return filas.stream().collect(Collectors.toMap(Conteo::id, Conteo::cantidad));
    }
}
