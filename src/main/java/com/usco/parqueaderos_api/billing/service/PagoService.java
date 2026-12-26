package com.usco.parqueaderos_api.billing.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.billing.dto.PagoDTO;
import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.billing.entity.MetodoPago;
import com.usco.parqueaderos_api.billing.entity.Pago;
import com.usco.parqueaderos_api.billing.repository.FacturaRepository;
import com.usco.parqueaderos_api.billing.repository.PagoRepository;
import com.usco.parqueaderos_api.caja.service.MovimientosCajaService;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.validation.Motivo;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;
import static com.usco.parqueaderos_api.common.util.Filtro.siViene;

/** Cobros de una factura. La lee con bloqueo: dos cobros a la vez nunca suman más que su valor. */
@Service
@RequiredArgsConstructor
public class PagoService {

    private static final Set<String> ESTADOS_INICIALES = Set.of(Pago.COMPLETADO, Pago.PENDIENTE, Pago.FALLIDO);

    private final PagoRepository pagoRepository;
    private final FacturaRepository facturaRepository;
    private final MovimientosCajaService caja;
    private final UsuarioNombreResolver nombres;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public Page<PagoDTO> findAll(Long parqueaderoId, String estado, Pageable pagina) {
        return pagoRepository.findAll(
                acceso.<Pago>visiblesOMias("factura.parqueadero", "factura.vehiculo.persona.id", acceso::miPersonaId)
                        .and(siViene("factura.parqueadero.id", parqueaderoId)).and(siViene("estado", estado)), pagina)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public PagoDTO findById(Long id) {
        Pago pago = porId(pagoRepository, "Pago", id);
        acceso.exigirGestionODueno(pago.getFactura().getParqueadero(), pago.getFactura().getVehiculo().idPersona());
        return toDTO(pago);
    }

    @Transactional
    @Auditable(tabla = "pago", accion = "CREATE")
    public PagoDTO save(PagoDTO dto) {
        acceso.exigirOperador();
        Factura factura = bloqueada(dto.getFacturaId());
        acceso.exigirGestion(factura.getParqueadero());
        if (Factura.PAGADA.equals(factura.getEstado())) {
            throw new BusinessException("La factura ya esta pagada", "ERR_INVOICE_ALREADY_PAID");
        }
        exigirSinAnular(factura);
        if (dto.getMonto() == null || dto.getMonto() <= 0) {
            throw new BusinessException("El monto debe ser mayor a cero", "ERR_INVALID_AMOUNT");
        }
        exigirQueQuepa(dto.getMonto(), factura);
        if (!MetodoPago.esValido(dto.getMetodo())) {
            throw new BusinessException("Metodo de pago no valido: " + dto.getMetodo(), "ERR_INVALID_PAYMENT_METHOD");
        }

        Pago pago = new Pago();
        pago.setFactura(factura);
        pago.setMonto(dto.getMonto());
        pago.setMetodo(MetodoPago.normalizar(dto.getMetodo()));
        pago.setFechaHora(LocalDateTime.now());
        pago.setEstado(estadoInicial(dto.getEstado()));
        pago.setCreadoPorUsuarioId(acceso.miUsuarioId());
        pago.setOperadorNombreSnapshot(nombres.nombreOf(acceso.miUsuarioId()));
        pagoRepository.save(pago);
        if (pago.esEfectivoCobrado()) caja.ingresarPagoEfectivo(pago);
        recalcular(factura);
        return toDTO(pago);
    }

    /** Conciliación: solo cambia el estado. El monto, el método y la factura de un pago no se tocan. */
    @Transactional
    @Auditable(tabla = "pago", accion = "UPDATE")
    public PagoDTO update(Long id, PagoDTO dto) {
        acceso.exigirSuperAdmin();
        Pago pago = bloqueado(id);
        if (dto.getEstado() != null) cambiarEstado(pago, dto.getEstado().toUpperCase(Locale.ROOT));
        return toDTO(pago);
    }

    /** Reverso con motivo: contracargo del banco, error de quien cobró o devolución. */
    @Transactional
    @Auditable(tabla = "pago", accion = "ANULAR", requiereMotivo = true)
    public PagoDTO anular(Long id, String motivo) {
        acceso.exigirSuperAdmin();
        Motivo.exigir(motivo, "Motivo obligatorio para anular (min 10 caracteres)", "ERR_MISSING_FIELDS");
        Pago pago = bloqueado(id);
        if (Pago.ANULADO.equals(pago.getEstado()) || Pago.FALLIDO.equals(pago.getEstado())) {
            throw new BusinessException("El pago ya esta anulado o fallido", "ERR_PAGO_YA_ANULADO");
        }
        pago.setMotivoAnulacion(motivo);
        pago.setAnuladoEn(LocalDateTime.now());
        pago.setAnuladoPorUsuarioId(acceso.miUsuarioId());
        cambiarEstado(pago, Pago.ANULADO);
        return toDTO(pago);
    }

    @Transactional
    @Auditable(tabla = "pago", accion = "DELETE_FISICO", requiereMotivo = true)
    public void delete(Long id) {
        acceso.exigirSuperAdmin();
        Pago pago = bloqueado(id);
        Factura factura = bloqueada(pago.getFactura().getId());
        pagoRepository.delete(pago);
        recalcular(factura);
    }

    /** El dinero cuenta el día en que se confirma: así entra en ese cierre y no en uno ya sacado. El recuperado ya contó en el suyo. */
    private void cambiarEstado(Pago pago, String nuevo) {
        Factura factura = bloqueada(pago.getFactura().getId());
        if (Pago.COMPLETADO.equals(nuevo) && !nuevo.equals(pago.getEstado())) {
            exigirSinAnular(factura);
            exigirQueQuepa(pago.getMonto(), factura);
            if (!Pago.ANULADO.equals(pago.getEstado())) pago.setFechaHora(LocalDateTime.now());
        }
        boolean estabaEnCaja = pago.esEfectivoCobrado();
        pago.setEstado(nuevo);
        if (estabaEnCaja && !pago.esEfectivoCobrado()) caja.devolverPagoEfectivo(pago);
        if (!estabaEnCaja && pago.esEfectivoCobrado()) caja.ingresarPagoEfectivo(pago);
        recalcular(factura);
    }

    private static void exigirSinAnular(Factura factura) {
        if (Factura.ANULADA.equals(factura.getEstado())) {
            throw new BusinessException("La factura esta anulada", "ERR_INVOICE_VOID");
        }
    }

    private void exigirQueQuepa(double monto, Factura factura) {
        double pendiente = factura.getValorTotal() - pagoRepository.sumarCompletados(factura.getId());
        if (monto > pendiente + Factura.TOLERANCIA) {
            throw new BusinessException("El monto " + monto + " excede el saldo pendiente " + pendiente,
                    "ERR_INSUFFICIENT_FUNDS");
        }
    }

    /** PAGADA cuando lo cobrado cubre su valor. Si deja de cubrirlo se debe otra vez, salvo que su ticket esté anulado. */
    private void recalcular(Factura factura) {
        if (Factura.ANULADA.equals(factura.getEstado())) return;
        boolean cubierta = pagoRepository.sumarCompletados(factura.getId()) >= factura.getValorTotal() - Factura.TOLERANCIA;
        boolean seDebe = !Ticket.ANULADO.equals(factura.getTicket().getEstado());
        factura.setEstado(cubierta ? Factura.PAGADA : seDebe ? Factura.PENDIENTE : Factura.ANULADA);
    }

    private Pago bloqueado(Long id) {
        return pagoRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Pago", id));
    }

    private Factura bloqueada(Long id) {
        return facturaRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Factura", id));
    }

    private static String estadoInicial(String pedido) {
        String estado = pedido == null ? Pago.COMPLETADO : pedido.toUpperCase(Locale.ROOT);
        if (!ESTADOS_INICIALES.contains(estado)) {
            throw new BusinessException("Estado invalido: " + estado, "ERR_INVALID_STATE");
        }
        return estado;
    }

    private PagoDTO toDTO(Pago pago) {
        PagoDTO dto = new PagoDTO();
        dto.setId(pago.getId());
        dto.setFechaHora(pago.getFechaHora());
        dto.setMonto(pago.getMonto());
        dto.setMetodo(pago.getMetodo());
        dto.setEstado(pago.getEstado());
        dto.setFacturaId(pago.getFactura().getId());
        dto.setCreadoPorUsuarioId(pago.getCreadoPorUsuarioId());
        dto.setCreadoPorUsuarioNombre(nombres.nombreOf(pago.getCreadoPorUsuarioId()));
        dto.setAnuladoPorUsuarioId(pago.getAnuladoPorUsuarioId());
        dto.setAnuladoPorUsuarioNombre(nombres.nombreOf(pago.getAnuladoPorUsuarioId()));
        dto.setOperadorNombreSnapshot(pago.getOperadorNombreSnapshot());
        return dto;
    }
}
