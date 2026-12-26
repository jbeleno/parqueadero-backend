package com.usco.parqueaderos_api.common.util;

import jakarta.persistence.criteria.Path;
import org.springframework.data.jpa.domain.Specification;

/** Condiciones sobre un atributo al que se llega por una ruta con puntos: «parqueadero.empresa.id». */
public final class Filtro {

    private Filtro() {}

    /** Sin valor no filtra. */
    public static <T> Specification<T> siViene(String ruta, Object valor) {
        return valor == null ? Specification.unrestricted() : (fila, consulta, cb) -> cb.equal(atributo(fila, ruta), valor);
    }

    public static Path<?> atributo(Path<?> desde, String ruta) {
        Path<?> actual = desde;
        for (String paso : ruta.split("\\.")) {
            if (!paso.isEmpty()) actual = actual.get(paso);
        }
        return actual;
    }
}
