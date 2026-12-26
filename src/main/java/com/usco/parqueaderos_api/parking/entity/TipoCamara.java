package com.usco.parqueaderos_api.parking.entity;

/** ENTRADA abre un ticket con la placa que lee, SALIDA lo cierra y SEGURIDAD solo avisa. */
public enum TipoCamara {
    ENTRADA,
    SALIDA,
    SEGURIDAD;

    /** Default si no se reconoce. Conservador: SEGURIDAD (no dispara accion auto). */
    public static TipoCamara fromString(String s) {
        if (s == null || s.isBlank()) return SEGURIDAD;
        try {
            return TipoCamara.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return SEGURIDAD;
        }
    }
}
