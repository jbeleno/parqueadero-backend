package com.usco.parqueaderos_api.tariff.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/** Cada cuánto cobra una tarifa. Lo empezado se cobra entero. */
enum UnidadTarifa {
    MINUTO("minuto", "minute"),
    HORA("hora", "hour"),
    FRACCION("fraccion", "fraction"),
    DIA("dia", "day"),
    PLANA("plana", "plano", "flat", "fija", "fijo");

    private static final int FRACCION_POR_DEFECTO = 60;

    private final Set<String> nombres;

    UnidadTarifa(String... nombres) {
        this.nombres = Set.of(nombres);
    }

    /** Hay tarifas guardadas como «Por Hora», «POR_HORA», «hora» o «hour»: todas valen. */
    static UnidadTarifa de(String escrita) {
        if (escrita == null) throw new BusinessException("Tarifa sin unidad definida", "ERR_TARIFA_UNIDAD");
        String letras = Normalizer.normalize(escrita, Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        String nombre = letras.replaceFirst("^(por|by)", "");
        return Arrays.stream(values()).filter(unidad -> unidad.nombres.contains(nombre)).findFirst()
                .orElseThrow(() -> new BusinessException("Unidad de tarifa no soportada: " + escrita,
                        "ERR_TARIFA_UNIDAD_DESCONOCIDA"));
    }

    double cobrar(double valor, long minutos, Integer minutosFraccion) {
        return switch (this) {
            case MINUTO -> minutos * valor;
            case HORA -> Math.ceil(minutos / 60.0) * valor;
            case FRACCION -> Math.ceil((double) minutos
                    / (minutosFraccion != null && minutosFraccion > 0 ? minutosFraccion : FRACCION_POR_DEFECTO)) * valor;
            case DIA -> Math.ceil(minutos / 1440.0) * valor;
            case PLANA -> valor;
        };
    }
}
