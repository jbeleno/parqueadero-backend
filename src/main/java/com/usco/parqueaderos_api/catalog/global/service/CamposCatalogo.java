package com.usco.parqueaderos_api.catalog.global.service;

/** Los cuerpos de los catálogos llegan sin tipo: un valor que no se entiende cuenta como que no vino. */
public final class CamposCatalogo {

    private CamposCatalogo() {}

    public static String texto(Object valor) {
        return valor == null ? null : valor.toString();
    }

    public static Integer entero(Object valor) {
        Long numero = numero(valor);
        return numero == null ? null : numero.intValue();
    }

    public static Long numero(Object valor) {
        if (valor instanceof Number n) return n.longValue();
        try {
            return valor == null ? null : Long.valueOf(valor.toString());
        } catch (NumberFormatException noEsNumero) {
            return null;
        }
    }

    public static boolean booleano(Object valor, boolean siFalta) {
        return valor == null ? siFalta : Boolean.parseBoolean(valor.toString());
    }
}
