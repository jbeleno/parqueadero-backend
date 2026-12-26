package com.usco.parqueaderos_api.vehicle.entity;

import java.util.Locale;

/** «abc-123», « ABC 123» y «ABC123» son la misma placa: así la guarda el sistema y así la lee la cámara. */
public final class Placa {

    private Placa() {}

    public static String normalizar(String texto) {
        return texto == null ? "" : texto.replaceAll("[\\s.·-]", "").toUpperCase(Locale.ROOT);
    }
}
