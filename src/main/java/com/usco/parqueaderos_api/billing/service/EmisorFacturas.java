package com.usco.parqueaderos_api.billing.service;

import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.billing.entity.ResolucionDian;
import com.usco.parqueaderos_api.billing.repository.FacturaRepository;
import com.usco.parqueaderos_api.billing.repository.PagoRepository;
import com.usco.parqueaderos_api.billing.repository.ResolucionDianRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.subscription.repository.MovimientoSaldoRepository;
import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.tariff.service.TarifaCalculatorService;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/** El único sitio donde nace una factura: al cobrar una salida, a mano o recuperando las que faltan. */
@Service
@RequiredArgsConstructor
public class EmisorFacturas {

    public static final String AUTO = "AUTO";
    public static final String MANUAL = "MANUAL";

    private final FacturaRepository facturaRepository;
    private final ResolucionDianRepository resolucionRepository;
    private final MovimientoSaldoRepository saldoRepository;
    private final PagoRepository pagoRepository;
    private final TarifaCalculatorService tarifas;
    private final UsuarioNombreResolver nombres;

    /** Lo que falta por cobrar del ticket: su monto menos lo que ya pagó el saldo prepago. */
    @Transactional(readOnly = true)
    public double porCobrar(Ticket ticket) {
        if (!Ticket.CERRADO.equals(ticket.getEstado()) || ticket.getMontoCalculado() == null) return 0.0;
        return ticket.getMontoCalculado() + saldoRepository.sumarPorTicket(ticket.getId());
    }

    @Transactional(readOnly = true)
    public Optional<Factura> vigente(Ticket ticket) {
        return facturaRepository.findVigentePorTicket(ticket.getId());
    }

    /** Vacío si no hay nada que cobrar o el ticket ya tiene factura. */
    @Transactional
    public Optional<Factura> emitirSiFalta(Ticket ticket, String origen, Long emisorId, LocalDateTime fecha) {
        double valor = porCobrar(ticket);
        if (valor <= Factura.TOLERANCIA || vigente(ticket).isPresent()) return Optional.empty();
        return Optional.of(emitir(ticket, valor, origen, emisorId, fecha));
    }

    /** La factura sin pagar cae con su ticket. A medio pagar no: ese dinero hay que devolverlo antes. */
    @Transactional
    public void anularPendiente(Ticket ticket) {
        facturaRepository.findPendientePorTicketForUpdate(ticket.getId()).ifPresent(this::anular);
    }

    /** La factura tiene que venir bloqueada, para que no entre un pago mientras se anula. */
    void anular(Factura factura) {
        if (pagoRepository.sumarCompletados(factura.getId()) > 0) {
            throw new BusinessException("La factura tiene pagos: anúlalos antes", "ERR_FACTURA_CON_PAGOS");
        }
        factura.setEstado(Factura.ANULADA);
    }

    @Transactional
    public Factura emitir(Ticket ticket, double valor, String origen, Long emisorId, LocalDateTime fecha) {
        Factura factura = new Factura();
        factura.setTicket(ticket);
        factura.setParqueadero(ticket.getParqueadero());
        factura.setVehiculo(ticket.getVehiculo());
        factura.setFechaHora(fecha);
        factura.setValorTotal(valor);
        factura.setEstado(Factura.PENDIENTE);
        factura.setOrigen(origen);
        factura.setEmitidoPorUsuarioId(emisorId);
        factura.setEmitidoPorNombreSnapshot(nombres.nombreOf(emisorId));
        ponerCliente(factura, ticket);
        ponerIva(factura, ticket.getTarifa());
        numerar(factura);
        return facturaRepository.save(factura);
    }

    /** Los datos del momento de la entrada; los tickets viejos no los tienen y valen los de hoy. */
    private static void ponerCliente(Factura factura, Ticket ticket) {
        Vehiculo vehiculo = ticket.getVehiculo();
        factura.setPlacaSnapshot(ticket.getPlacaSnapshot() != null ? ticket.getPlacaSnapshot() : vehiculo.getPlaca());
        factura.setClienteNombreSnapshot(ticket.getDuenoNombreSnapshot());
        factura.setClienteDocumentoSnapshot(ticket.getDuenoDocumentoSnapshot());
        if (ticket.getDuenoNombreSnapshot() == null && vehiculo.getPersona() != null) {
            factura.setClienteNombreSnapshot(vehiculo.getPersona().nombreCompleto());
            factura.setClienteDocumentoSnapshot(vehiculo.getPersona().getNumeroDocumento());
        }
    }

    private void ponerIva(Factura factura, Tarifa tarifa) {
        TarifaCalculatorService.BreakdownIva desglose = tarifas.desagregarIva(tarifa, factura.getValorTotal());
        if (desglose.iva() <= 0) return;
        factura.setBaseImponible(desglose.base());
        factura.setIvaMonto(desglose.iva());
        factura.setIvaPorcentaje(tarifa.getIvaPorcentaje());
    }

    /** Toma el siguiente número de la resolución principal. Sin resolución, o agotada, la factura sale sin número. */
    private void numerar(Factura factura) {
        resolucionRepository.findPrincipalForUpdate(factura.getParqueadero().getId())
                .filter(ResolucionDian::tieneNumeros)
                .ifPresent(resolucion -> {
                    factura.setResolucionDian(resolucion);
                    factura.setPrefijo(resolucion.getPrefijo());
                    factura.setConsecutivo(resolucion.tomarNumero());
                });
    }
}
