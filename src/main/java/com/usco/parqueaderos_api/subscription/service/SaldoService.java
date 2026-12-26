package com.usco.parqueaderos_api.subscription.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.validation.Motivo;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.subscription.dto.MovimientoSaldoDTO;
import com.usco.parqueaderos_api.subscription.dto.SuscripcionDTO;
import com.usco.parqueaderos_api.subscription.entity.EstadoSuscripcion;
import com.usco.parqueaderos_api.subscription.entity.MovimientoSaldo;
import com.usco.parqueaderos_api.subscription.entity.Suscripcion;
import com.usco.parqueaderos_api.subscription.entity.TipoMovimiento;
import com.usco.parqueaderos_api.subscription.entity.TipoSuscripcion;
import com.usco.parqueaderos_api.subscription.repository.MovimientoSaldoRepository;
import com.usco.parqueaderos_api.subscription.repository.SuscripcionRepository;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * El saldo de los abonos prepago. Cada cambio deja un movimiento que ya no se toca, y la suscripción se lee con
 * bloqueo para que dos cambios a la vez no se pisen.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SaldoService {

    private static final double CERO = 0.0001;

    private final SuscripcionRepository suscripcionRepo;
    private final MovimientoSaldoRepository movimientoRepo;
    private final PuntoParqueoRepository puntos;
    private final SuscripcionService suscripciones;
    private final SuscripcionMapper mapper;
    private final ControlAcceso acceso;

    /** Suma al abono activo del vehículo, que vuelve a tener su vigencia entera, o le abre uno si no tiene. */
    @Transactional
    @Auditable(tabla = "suscripcion", accion = "ABONO")
    public SuscripcionDTO abonar(Long vehiculoId, Long parqueaderoId, Long tarifaId, double monto) {
        Optional<Suscripcion> activo = suscripcionRepo.findAbonoActivoForUpdate(vehiculoId, parqueaderoId);
        if (activo.isEmpty()) {
            SuscripcionDTO nueva = suscripciones.crear(vehiculoId, parqueaderoId, tarifaId,
                    TipoSuscripcion.ABONO_PREPAGO, monto, null);
            return mapper.resumen(suscripcionRepo.getReferenceById(nueva.getId()));
        }
        Suscripcion abono = activo.get();
        acceso.exigirGestion(abono.getParqueadero());
        if (!abono.getFechaFin().isAfter(LocalDateTime.now())) soltarPuntoVendido(abono);
        mover(abono, monto, TipoMovimiento.ABONO, "Recarga de saldo", null);
        abono.setFechaFin(SuscripcionService.fin(LocalDateTime.now(), TipoSuscripcion.ABONO_PREPAGO));
        return mapper.resumen(abono);
    }

    /** Corrección manual, a favor o en contra. */
    @Transactional
    @Auditable(tabla = "movimiento_saldo", accion = "AJUSTE", requiereMotivo = true)
    public MovimientoSaldoDTO ajustar(Long suscripcionId, double monto, String motivo) {
        Motivo.exigir(motivo, "El motivo de ajuste es obligatorio (min 10 caracteres)", "ERR_MISSING_FIELDS");
        Suscripcion suscripcion = bloqueada(suscripcionId);
        double resultante = saldo(suscripcion) + monto;
        if (resultante < 0) {
            throw new BusinessException("El ajuste dejaria saldo negativo (" + resultante + ")", "ERR_INVALID_AMOUNT");
        }
        return mapper.movimiento(mover(suscripcion, monto, TipoMovimiento.AJUSTE, motivo, null));
    }

    /** Paga con saldo lo que alcance y dice cuánto quedó sin cubrir. Al llegar a cero el abono queda AGOTADA. */
    @Transactional
    public Descuento descontar(Long suscripcionId, double solicitado, Ticket ticket) {
        Suscripcion suscripcion = bloqueada(suscripcionId);
        double descontado = Math.min(saldo(suscripcion), solicitado);
        mover(suscripcion, -descontado, TipoMovimiento.CONSUMO, "Consumo ticket #" + ticket.getId(), ticket);
        if (saldo(suscripcion) <= CERO) suscripcion.setEstado(EstadoSuscripcion.AGOTADA);
        return new Descuento(descontado, solicitado - descontado, saldo(suscripcion));
    }

    /** Devuelve lo que un ticket gastó de saldo, al abono activo del vehículo o, si no tiene, al que lo pagó. */
    @Transactional
    public double reversarConsumo(Ticket ticket) {
        double gastado = -movimientoRepo.sumarPorTicket(ticket.getId());
        if (ticket.getSuscripcionId() == null || gastado <= CERO) return 0.0;
        Suscripcion destino = suscripcionRepo
                .findAbonoActivoForUpdate(ticket.getVehiculo().getId(), ticket.getParqueadero().getId())
                .orElseGet(() -> bloqueada(ticket.getSuscripcionId()));
        mover(destino, gastado, TipoMovimiento.REVERSO, "Reverso por anulacion ticket #" + ticket.getId(), ticket);
        return gastado;
    }

    @Transactional(readOnly = true)
    public List<MovimientoSaldoDTO> historial(Long suscripcionId) {
        suscripcionRepo.findById(suscripcionId).ifPresent(s -> acceso.exigirGestion(s.getParqueadero()));
        return movimientoRepo.findBySuscripcionIdOrderByFechaDesc(suscripcionId).stream().map(mapper::movimiento).toList();
    }

    private MovimientoSaldo mover(Suscripcion suscripcion, double monto, TipoMovimiento tipo, String motivo, Ticket ticket) {
        suscripcion.setSaldoRestante(saldo(suscripcion) + monto);
        if (suscripcion.getEstado() == EstadoSuscripcion.AGOTADA && tipo == TipoMovimiento.REVERSO) {
            soltarPuntoVendido(suscripcion);
            suscripcion.setEstado(EstadoSuscripcion.ACTIVA);
        }
        MovimientoSaldo movimiento = new MovimientoSaldo();
        movimiento.setSuscripcion(suscripcion);
        movimiento.setMonto(monto);
        movimiento.setSaldoResultante(suscripcion.getSaldoRestante());
        movimiento.setTicket(ticket);
        movimiento.setTipo(tipo);
        movimiento.setMotivo(motivo);
        movimiento.setFecha(LocalDateTime.now());
        movimiento.setRegistradoPorUsuarioId(acceso.miUsuarioIdSiHay());
        return movimientoRepo.save(movimiento);
    }

    /** Mientras estuvo vencida o agotada, su punto fijo pudo venderse a otra. */
    private void soltarPuntoVendido(Suscripcion suscripcion) {
        PuntoParqueo punto = suscripcion.getPuntoParqueoReservado();
        if (punto == null) return;
        puntos.findByIdForUpdate(punto.getId());
        if (suscripcionRepo.findActivaByPuntoReservado(punto.getId()).isPresent()) {
            suscripcion.setPuntoParqueoReservado(null);
        }
    }

    private Suscripcion bloqueada(Long id) {
        return suscripcionRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Suscripcion", id));
    }

    private static double saldo(Suscripcion suscripcion) {
        return suscripcion.getSaldoRestante() == null ? 0.0 : suscripcion.getSaldoRestante();
    }

    public record Descuento(double descontado, double pendiente, double saldoRestante) {}
}
