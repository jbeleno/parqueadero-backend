package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.common.util.HojaTermica;
import com.usco.parqueaderos_api.parking.entity.Empresa;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;

/** Con lo que empieza todo papel que imprime un parqueadero: quién lo emite y el encabezado que haya escrito. */
public final class MembreteRecibo {

    private MembreteRecibo() {}

    public static void imprimir(HojaTermica hoja, Parqueadero parqueadero) {
        Empresa empresa = parqueadero.getEmpresa();
        hoja.centrado(empresa.getNombre());
        if (empresa.getNit() != null) hoja.centrado("NIT " + empresa.getNit());
        hoja.centrado(parqueadero.getNombre());
        if (parqueadero.getDireccion() != null) hoja.centrado(parqueadero.getDireccion());
        if (parqueadero.getTelefono() != null) hoja.centrado("Tel: " + parqueadero.getTelefono());
        hoja.parrafo(parqueadero.getRegimenTributario());
        String propio = parqueadero.getEncabezadoRecibo();
        if (propio != null && !propio.isBlank()) hoja.separador().parrafo(propio);
    }
}
