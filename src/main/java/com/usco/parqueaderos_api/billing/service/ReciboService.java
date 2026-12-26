package com.usco.parqueaderos_api.billing.service;

import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.billing.entity.Pago;
import com.usco.parqueaderos_api.billing.entity.ResolucionDian;
import com.usco.parqueaderos_api.billing.repository.PagoRepository;
import com.usco.parqueaderos_api.common.util.HojaTermica;
import com.usco.parqueaderos_api.parking.entity.Empresa;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReciboService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final FacturaService facturas;
    private final PagoRepository pagoRepository;

    @Transactional(readOnly = true)
    public String generarTxt(Long facturaId) {
        Factura factura = facturas.legible(facturaId);
        HojaTermica hoja = new HojaTermica().linea("");
        encabezado(hoja, factura.getParqueadero());
        hoja.separador().centrado("RECIBO DE PARQUEO").linea("Factura #" + factura.getId());
        if (factura.numero() != null) hoja.linea("Numero: " + factura.numero());
        hoja.linea("Fecha:  " + factura.getFechaHora().format(FECHA)).separador();
        estadia(hoja, factura.getTicket());
        hoja.separador();
        cobro(hoja, factura);
        hoja.separador();
        if (resolucion(hoja, factura)) hoja.linea("");
        if (hoja.parrafo(factura.getParqueadero().getPieRecibo())) hoja.linea("");
        return hoja.centrado("Gracias por su preferencia").linea("").toString();
    }

    private static void encabezado(HojaTermica hoja, Parqueadero parqueadero) {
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

    private static void estadia(HojaTermica hoja, Ticket ticket) {
        hoja.linea("Ticket #" + ticket.getId())
                .linea("Vehiculo: " + ticket.getVehiculo().getPlaca())
                .linea("Entrada: " + ticket.getFechaHoraEntrada().format(FECHA));
        if (ticket.getFechaHoraSalida() == null) return;
        long minutos = Duration.between(ticket.getFechaHoraEntrada(), ticket.getFechaHoraSalida()).toMinutes();
        hoja.linea("Salida:  " + ticket.getFechaHoraSalida().format(FECHA))
                .linea("Duracion: " + minutos / 60 + "h " + minutos % 60 + "min");
    }

    private void cobro(HojaTermica hoja, Factura factura) {
        if (factura.getBaseImponible() != null && factura.getIvaMonto() != null) {
            hoja.campo("Base imponible", pesos(factura.getBaseImponible()));
            hoja.campo("IVA " + String.format("%.0f", factura.getIvaPorcentaje()) + "%", pesos(factura.getIvaMonto()));
        }
        hoja.campo("TOTAL", pesos(factura.getValorTotal())).campo("Estado", factura.getEstado());

        List<Pago> cobrados = pagoRepository.findByFacturaId(factura.getId()).stream()
                .filter(pago -> Pago.COMPLETADO.equals(pago.getEstado())).toList();
        if (cobrados.isEmpty()) return;
        hoja.separador().centrado("PAGOS");
        cobrados.forEach(pago -> hoja.campo(pago.getMetodo() + " " + pago.getFechaHora().format(FECHA), pesos(pago.getMonto())));
    }

    /** La resolución con la que se emitió o, en facturas sin ella, el texto libre del parqueadero. */
    private static boolean resolucion(HojaTermica hoja, Factura factura) {
        ResolucionDian resolucion = factura.getResolucionDian();
        if (resolucion == null) return hoja.parrafo(factura.getParqueadero().getResolucionDian());

        String prefijo = resolucion.getPrefijo() == null ? "" : resolucion.getPrefijo();
        hoja.centrado("Resolucion DIAN: " + resolucion.getNumeroResolucion())
                .centrado("Emitida: " + resolucion.getFechaResolucion())
                .centrado("Vigencia: " + resolucion.getVigenteDesde() + " a " + resolucion.getVigenteHasta())
                .centrado("Numeracion: " + prefijo + resolucion.getRangoInicial() + " a " + prefijo + resolucion.getRangoFinal());
        hoja.parrafo(resolucion.getRegimenTributario());
        hoja.parrafo(resolucion.getDescripcion());
        return true;
    }

    private static String pesos(double valor) {
        return String.format(Locale.US, "$%,.0f", valor);
    }
}
