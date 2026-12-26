package com.usco.parqueaderos_api.common.util;

/** Texto de ancho fijo para una impresora térmica de 80 mm. */
public class HojaTermica {

    private static final int COLUMNAS = 48;

    private final StringBuilder texto = new StringBuilder();

    public HojaTermica linea(String contenido) {
        texto.append(contenido).append('\n');
        return this;
    }

    public HojaTermica centrado(String contenido) {
        String linea = contenido == null ? "" : contenido;
        return linea(" ".repeat(Math.max(0, (COLUMNAS - linea.length()) / 2)) + linea);
    }

    /** Cada renglón centrado. Un texto vacío no escribe nada y lo dice. */
    public boolean parrafo(String contenido) {
        if (contenido == null || contenido.isBlank()) return false;
        for (String renglon : contenido.split("\n")) centrado(renglon);
        return true;
    }

    public HojaTermica separador() {
        return linea("-".repeat(COLUMNAS));
    }

    public HojaTermica campo(String nombre, String valor) {
        return linea(nombre + " ".repeat(Math.max(1, COLUMNAS - nombre.length() - valor.length())) + valor);
    }

    @Override
    public String toString() {
        return texto.toString();
    }
}
