package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.common.util.HojaTermica;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.service.MembreteRecibo;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * El papel que se entrega al entrar. Lleva lo que el artículo 90 de la Ley 1801 de 2016 pide al parqueadero abierto al
 * público: identificación del vehículo, hora de ingreso, póliza y aseguradora, cómo reclamar y los bienes que se dejan.
 */
@Service
@RequiredArgsConstructor
public class ReciboIngresoService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final TicketConsultaService tickets;

    @Transactional(readOnly = true)
    public String generarTxt(Long ticketId) {
        Ticket ticket = tickets.legible(ticketId);
        Parqueadero parqueadero = ticket.getParqueadero();
        HojaTermica hoja = new HojaTermica().linea("");
        MembreteRecibo.imprimir(hoja, parqueadero);
        hoja.separador().centrado("RECIBO DE INGRESO")
                .linea("Ticket #" + ticket.getId())
                .linea("Placa:   " + ticket.getPlacaSnapshot())
                .linea("Tipo:    " + ticket.getTipoVehiculoSnapshot())
                .linea("Ingreso: " + ticket.getFechaHoraEntrada().format(FECHA))
                .linea("Puesto:  " + ticket.getPuntoParqueoNombreSnapshot())
                .linea("Tarifa:  " + tarifa(ticket))
                .separador()
                .linea("Bienes que se dejan en el vehiculo:")
                .texto(oSiNo(ticket.getBienesDeclarados(), "Ninguno declarado"))
                .separador();
        seguro(hoja, parqueadero);
        hoja.linea("Reclamaciones:").texto(oSiNo(parqueadero.getReclamaciones(), "En la administracion del parqueadero"));
        return hoja.separador().centrado("Conserve este recibo para retirar el vehiculo").linea("").toString();
    }

    private static void seguro(HojaTermica hoja, Parqueadero parqueadero) {
        if (parqueadero.getPolizaNumero() == null) return;
        hoja.texto("Poliza de responsabilidad civil No. " + parqueadero.getPolizaNumero());
        if (parqueadero.getPolizaAseguradora() != null) hoja.texto("Aseguradora: " + parqueadero.getPolizaAseguradora());
    }

    /** La de la entrada, que es con la que se cobra. */
    private static String tarifa(Ticket ticket) {
        return String.format(Locale.US, "%s, $%,.0f por %s", ticket.getTarifaNombreSnapshot(),
                ticket.getTarifaValorSnapshot(), ticket.getTarifaUnidadSnapshot().toLowerCase(Locale.ROOT));
    }

    private static String oSiNo(String texto, String otro) {
        return texto == null || texto.isBlank() ? otro : texto;
    }
}
