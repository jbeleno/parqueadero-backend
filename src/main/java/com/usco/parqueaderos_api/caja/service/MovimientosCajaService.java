package com.usco.parqueaderos_api.caja.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.billing.entity.Pago;
import com.usco.parqueaderos_api.caja.dto.MovimientoCajaDTO;
import com.usco.parqueaderos_api.caja.entity.Caja;
import com.usco.parqueaderos_api.caja.entity.MovimientoCaja;
import com.usco.parqueaderos_api.caja.entity.TipoMovimientoCaja;
import com.usco.parqueaderos_api.caja.repository.CajaRepository;
import com.usco.parqueaderos_api.caja.repository.MovimientoCajaRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.validation.Motivo;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Todo lo que mueve el saldo de una caja. La lee con bloqueo: dos cobros a la vez suman los dos. */
@Slf4j
@Service
@RequiredArgsConstructor
public class MovimientosCajaService {

    private final CajaRepository cajaRepository;
    private final MovimientoCajaRepository movimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ControlAcceso acceso;

    @Transactional
    @Auditable(tabla = "movimiento_caja", accion = "RETIRO")
    public MovimientoCajaDTO retirar(Long cajaId, Double monto, String motivo) {
        Caja caja = manual(cajaId, monto, motivo);
        if (monto > caja.getSaldoCalculado()) {
            throw new BusinessException("Monto " + monto + " excede el saldo actual " + caja.getSaldoCalculado(),
                    "ERR_MONTO_EXCEDE_SALDO");
        }
        return MovimientoCajaDTO.de(sumar(caja, TipoMovimientoCaja.RETIRO, -monto, motivo, null));
    }

    @Transactional
    @Auditable(tabla = "movimiento_caja", accion = "DEPOSITO")
    public MovimientoCajaDTO depositar(Long cajaId, Double monto, String motivo) {
        return MovimientoCajaDTO.de(sumar(manual(cajaId, monto, motivo), TipoMovimientoCaja.DEPOSITO, monto, motivo, null));
    }

    /** Corrección a favor o en contra, también con la caja ya cerrada. */
    @Transactional
    @Auditable(tabla = "movimiento_caja", accion = "AJUSTE")
    public MovimientoCajaDTO ajustar(Long cajaId, Double monto, String motivo) {
        acceso.exigirSuperAdmin();
        exigirMotivo(motivo);
        if (monto == null) throw new BusinessException("monto es obligatorio", "ERR_MISSING_FIELDS");
        Caja caja = bloqueada(cajaId);
        MovimientoCaja ajuste = sumar(caja, TipoMovimientoCaja.AJUSTE, monto, motivo, null);
        if (caja.getSaldoContado() != null) caja.setDiferencia(caja.getSaldoContado() - caja.getSaldoCalculado());
        return MovimientoCajaDTO.de(ajuste);
    }

    /**
     * El efectivo entra en la caja abierta de quien cobra; el de un pago recuperado, en la que lo recibió. Sin caja abierta
     * el pago vale igual, pero no se arquea.
     */
    @Transactional
    public void ingresarPagoEfectivo(Pago pago) {
        Optional<Caja> anterior = cajaQueLoRecibio(pago);
        boolean sigueEnUnaYaCerrada = anterior.filter(caja -> !abierta(caja)
                && movimientoRepository.sumarDelPago(pago.getId(), caja.getId()) > 0).isPresent();
        if (sigueEnUnaYaCerrada) return;
        anterior.filter(MovimientosCajaService::abierta)
                .or(() -> cajaRepository.findAbiertaDeUsuarioForUpdate(acceso.miUsuarioId())).ifPresentOrElse(
                caja -> sumar(caja, TipoMovimientoCaja.INGRESO_PAGO, pago.getMonto(),
                        "Pago factura #" + pago.getFactura().getId(), pago),
                () -> log.warn("Pago EFECTIVO {} sin caja abierta: no entra en ningun arqueo", pago.getId()));
    }

    /** Saca de la caja el efectivo de un pago anulado. Si ya se cerró, su arqueo no se toca. */
    @Transactional
    public void devolverPagoEfectivo(Pago pago) {
        cajaQueLoRecibio(pago).filter(MovimientosCajaService::abierta).ifPresent(caja ->
                sumar(caja, TipoMovimientoCaja.AJUSTE, -pago.getMonto(), "Pago anulado #" + pago.getId(), pago));
    }

    private Optional<Caja> cajaQueLoRecibio(Pago pago) {
        return movimientoRepository.findFirstByPagoIdAndTipoOrderByIdDesc(pago.getId(), TipoMovimientoCaja.INGRESO_PAGO)
                .map(ingreso -> bloqueada(ingreso.getCaja().getId()));
    }

    private static boolean abierta(Caja caja) {
        return Caja.ABIERTA.equals(caja.getEstado());
    }

    MovimientoCaja sumar(Caja caja, TipoMovimientoCaja tipo, double monto, String motivo, Pago pago) {
        caja.setSaldoCalculado(caja.getSaldoCalculado() + monto);
        return anotar(caja, tipo, monto, motivo, pago, caja.getSaldoCalculado());
    }

    void anotarCierre(Caja caja, String motivo) {
        anotar(caja, TipoMovimientoCaja.CIERRE, 0.0, motivo, null, caja.getSaldoContado());
    }

    Caja bloqueada(Long id) {
        return cajaRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Caja", id));
    }

    static void exigirAbierta(Caja caja) {
        if (!abierta(caja)) {
            throw new BusinessException("La caja ya esta " + caja.getEstado(), "ERR_CAJA_NO_ABIERTA");
        }
    }

    private Caja manual(Long cajaId, Double monto, String motivo) {
        acceso.exigirEncargado();
        if (monto == null || monto <= 0) {
            throw new BusinessException("monto > 0 obligatorio", "ERR_INVALID_AMOUNT");
        }
        exigirMotivo(motivo);
        Caja caja = bloqueada(cajaId);
        acceso.exigirGestion(caja.getParqueadero());
        exigirAbierta(caja);
        return caja;
    }

    private MovimientoCaja anotar(Caja caja, TipoMovimientoCaja tipo, double monto, String motivo, Pago pago,
                                  double saldoResultante) {
        MovimientoCaja movimiento = new MovimientoCaja();
        movimiento.setCaja(caja);
        movimiento.setTipo(tipo);
        movimiento.setMonto(monto);
        movimiento.setPago(pago);
        movimiento.setMotivo(motivo);
        movimiento.setUsuario(porId(usuarioRepository, "Usuario", acceso.miUsuarioId()));
        movimiento.setSaldoResultante(saldoResultante);
        movimiento.setFechaHora(LocalDateTime.now());
        return movimientoRepository.save(movimiento);
    }

    private static void exigirMotivo(String motivo) {
        Motivo.exigir(motivo, "motivo obligatorio (min 10 caracteres)", "ERR_MISSING_FIELDS");
    }
}
