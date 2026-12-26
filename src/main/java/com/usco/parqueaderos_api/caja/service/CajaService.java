package com.usco.parqueaderos_api.caja.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.caja.dto.CajaDTO;
import com.usco.parqueaderos_api.caja.dto.MovimientoCajaDTO;
import com.usco.parqueaderos_api.caja.entity.Caja;
import com.usco.parqueaderos_api.caja.entity.TipoMovimientoCaja;
import com.usco.parqueaderos_api.caja.repository.CajaRepository;
import com.usco.parqueaderos_api.caja.repository.MovimientoCajaRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** El turno de caja: abrirla, cerrarla con arqueo y consultarla. */
@Service
@RequiredArgsConstructor
public class CajaService {

    private final CajaRepository cajaRepository;
    private final MovimientoCajaRepository movimientoRepository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MovimientosCajaService movimientos;
    private final ControlAcceso acceso;

    @Transactional
    @Auditable(tabla = "caja", accion = "ABRIR")
    public CajaDTO abrir(Long parqueaderoId, Double fondoInicial, String nombre, String observaciones) {
        if (fondoInicial == null || fondoInicial < 0) {
            throw new BusinessException("fondoInicial debe ser >= 0", "ERR_INVALID_AMOUNT");
        }
        Parqueadero parqueadero = porId(parqueaderoRepository, "Parqueadero", parqueaderoId);
        acceso.exigirGestion(parqueadero);
        cajaRepository.findFirstByUsuarioIdAndEstado(acceso.miUsuarioId(), Caja.ABIERTA).ifPresent(abierta -> {
            throw new BusinessException("Ya tienes una caja ABIERTA (id=" + abierta.getId() + "). Cierrala antes.",
                    "ERR_CAJA_YA_ABIERTA");
        });

        Caja caja = new Caja();
        caja.setUsuario(porId(usuarioRepository, "Usuario", acceso.miUsuarioId()));
        caja.setParqueadero(parqueadero);
        caja.setNombre(nombre);
        caja.setFondoInicial(fondoInicial);
        caja.setSaldoCalculado(0.0);
        caja.setEstado(Caja.ABIERTA);
        caja.setAbiertaEn(LocalDateTime.now());
        caja.setObservacionesApertura(observaciones);
        try {
            cajaRepository.saveAndFlush(caja);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("No puedes abrir 2 cajas a la vez", "ERR_CAJA_YA_ABIERTA");
        }
        movimientos.sumar(caja, TipoMovimientoCaja.APERTURA, fondoInicial,
                "Apertura de caja con fondo $" + fondoInicial, null);
        return CajaDTO.de(caja);
    }

    /** Arqueo: deja escrita la diferencia entre lo contado y lo calculado. */
    @Transactional
    @Auditable(tabla = "caja", accion = "CERRAR")
    public CajaDTO cerrar(Long id, Double saldoContado, String observaciones) {
        Caja caja = movimientos.bloqueada(id);
        exigirMiaOEncargado(caja);
        MovimientosCajaService.exigirAbierta(caja);
        if (saldoContado == null || saldoContado < 0) {
            throw new BusinessException("saldoContado >= 0 obligatorio", "ERR_INVALID_AMOUNT");
        }
        double diferencia = saldoContado - caja.getSaldoCalculado();
        caja.setSaldoContado(saldoContado);
        caja.setDiferencia(diferencia);
        caja.setEstado(Caja.CERRADA);
        caja.setCerradaEn(LocalDateTime.now());
        caja.setObservacionesCierre(observaciones);
        movimientos.anotarCierre(caja, "Cierre. Calculado=" + caja.getSaldoCalculado() + " contado=" + saldoContado
                + " diferencia=" + diferencia);
        return CajaDTO.de(caja);
    }

    @Transactional(readOnly = true)
    public Optional<CajaDTO> miCajaAbierta() {
        return cajaRepository.findFirstByUsuarioIdAndEstado(acceso.miUsuarioId(), Caja.ABIERTA).map(CajaDTO::de);
    }

    @Transactional(readOnly = true)
    public CajaDTO findById(Long id) {
        Caja caja = porId(cajaRepository, "Caja", id);
        acceso.exigirGestionOCuenta(caja.getParqueadero(), caja.getUsuario().getId());
        return CajaDTO.de(caja);
    }

    @Transactional(readOnly = true)
    public List<MovimientoCajaDTO> movimientos(Long id) {
        cajaRepository.findById(id).ifPresent(caja ->
                acceso.exigirGestionOCuenta(caja.getParqueadero(), caja.getUsuario().getId()));
        return movimientoRepository.findByCajaIdOrderByFechaHoraAsc(id).stream().map(MovimientoCajaDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public List<CajaDTO> listarPorParqueadero(Long parqueaderoId) {
        parqueaderoRepository.findById(parqueaderoId).ifPresent(acceso::exigirGestion);
        return cajaRepository.findByParqueaderoIdOrderByAbiertaEnDesc(parqueaderoId).stream().map(CajaDTO::de).toList();
    }

    /** El cajero cierra la suya; la de otra persona, solo quien administra el parqueadero. */
    private void exigirMiaOEncargado(Caja caja) {
        if (caja.getUsuario().getId().equals(acceso.miUsuarioId())) return;
        acceso.exigirEncargado();
        acceso.exigirGestion(caja.getParqueadero());
    }
}
