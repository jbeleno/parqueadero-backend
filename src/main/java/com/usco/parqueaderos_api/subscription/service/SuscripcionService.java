package com.usco.parqueaderos_api.subscription.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.subscription.dto.SuscripcionDTO;
import com.usco.parqueaderos_api.subscription.entity.EstadoSuscripcion;
import com.usco.parqueaderos_api.subscription.entity.Suscripcion;
import com.usco.parqueaderos_api.subscription.entity.TipoSuscripcion;
import com.usco.parqueaderos_api.subscription.event.SuscripcionCanceladaEvent;
import com.usco.parqueaderos_api.subscription.repository.SuscripcionRepository;
import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.tariff.repository.TarifaRepository;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import com.usco.parqueaderos_api.vehicle.repository.VehiculoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Mensualidades, pases de día y abonos: comprar, cancelar y consultar. */
@Slf4j
@Service
@RequiredArgsConstructor
public class SuscripcionService {

    private static final int DIAS_MENSUALIDAD = 30;
    private static final int HORAS_PASE_DIA = 24;
    private static final int DIAS_VIGENCIA_ABONO = 365;

    private final SuscripcionRepository suscripcionRepo;
    private final VehiculoRepository vehiculoRepo;
    private final ParqueaderoRepository parqueaderoRepo;
    private final TarifaRepository tarifaRepo;
    private final PuntoParqueoRepository puntoParqueoRepo;
    private final SuscripcionMapper mapper;
    private final ApplicationEventPublisher eventos;
    private final ControlAcceso acceso;

    /** Quien llama ya cobró {@code montoPagado}: queda fijo aunque la tarifa cambie después. */
    @Transactional
    @Auditable(tabla = "suscripcion", accion = "CREATE")
    public SuscripcionDTO crear(Long vehiculoId, Long parqueaderoId, Long tarifaId, TipoSuscripcion tipo,
                             Double montoPagado, Long puntoReservadoId) {
        Vehiculo vehiculo = porId(vehiculoRepo, "Vehiculo", vehiculoId);
        Parqueadero parqueadero = porId(parqueaderoRepo, "Parqueadero", parqueaderoId);
        Tarifa tarifa = porId(tarifaRepo, "Tarifa", tarifaId);
        acceso.exigirGestion(parqueadero);
        exigirTarifaValida(tarifa, tipo, parqueadero);
        suscripcionRepo.findFirstByVehiculoIdAndParqueaderoIdAndTipoAndEstado(
                vehiculoId, parqueaderoId, tipo, EstadoSuscripcion.ACTIVA).ifPresent(this::exigirVencida);

        LocalDateTime inicio = LocalDateTime.now();
        Suscripcion suscripcion = new Suscripcion();
        suscripcion.setVehiculo(vehiculo);
        suscripcion.setParqueadero(parqueadero);
        suscripcion.setTarifa(tarifa);
        suscripcion.setTipo(tipo);
        suscripcion.setEstado(EstadoSuscripcion.ACTIVA);
        suscripcion.setFechaInicio(inicio);
        suscripcion.setFechaFin(fin(inicio, tipo));
        suscripcion.setMontoPagado(montoPagado);
        if (tipo == TipoSuscripcion.ABONO_PREPAGO) suscripcion.setSaldoRestante(montoPagado);
        if (puntoReservadoId != null) suscripcion.setPuntoParqueoReservado(puntoLibre(puntoReservadoId, parqueadero));
        suscripcion.setFechaCreacion(inicio);
        suscripcion.setCreadoPorUsuarioId(acceso.miUsuarioId());
        try {
            return mapper.completa(suscripcionRepo.saveAndFlush(suscripcion));
        } catch (DataIntegrityViolationException e) {
            throw duplicada(tipo);
        }
    }

    @Transactional
    @Auditable(tabla = "suscripcion", accion = "CANCELAR")
    public SuscripcionDTO cancelar(Long id, boolean reembolsar) {
        Suscripcion suscripcion = gestionable(id);
        if (suscripcion.getEstado() == EstadoSuscripcion.CANCELADA) return mapper.completa(suscripcion);

        suscripcion.setEstado(EstadoSuscripcion.CANCELADA);
        suscripcion.setCanceladoPorUsuarioId(acceso.miUsuarioId());
        suscripcion.setCanceladoEn(LocalDateTime.now());
        log.info("Suscripcion {} cancelada, reembolso pedido: {} (monto={})", id, reembolsar, suscripcion.getMontoPagado());

        PuntoParqueo reservado = suscripcion.getPuntoParqueoReservado();
        if (reservado != null) {
            eventos.publishEvent(new SuscripcionCanceladaEvent(id, reservado.getId(), suscripcion.getParqueadero().getId()));
        }
        return mapper.completa(suscripcion);
    }

    @Transactional(readOnly = true)
    public SuscripcionDTO findById(Long id) {
        return mapper.completa(gestionable(id));
    }

    /** Solo las de los parqueaderos que alcanza quien pregunta. */
    @Transactional(readOnly = true)
    public List<SuscripcionDTO> findByVehiculo(Long vehiculoId) {
        return suscripcionRepo.findByVehiculoId(vehiculoId).stream()
                .filter(suscripcion -> acceso.gestiona(suscripcion.getParqueadero()))
                .map(mapper::completa).toList();
    }

    @Transactional(readOnly = true)
    public List<SuscripcionDTO> findActivasPorParqueadero(Long parqueaderoId) {
        parqueaderoRepo.findById(parqueaderoId).ifPresent(acceso::exigirGestion);
        return suscripcionRepo.findByParqueaderoIdAndEstadoOrderById(parqueaderoId, EstadoSuscripcion.ACTIVA).stream()
                .map(mapper::completa).toList();
    }

    private Suscripcion gestionable(Long id) {
        Suscripcion suscripcion = porId(suscripcionRepo, "Suscripcion", id);
        acceso.exigirGestion(suscripcion.getParqueadero());
        return suscripcion;
    }

    private static void exigirTarifaValida(Tarifa tarifa, TipoSuscripcion tipo, Parqueadero parqueadero) {
        if (!tarifa.getParqueadero().getId().equals(parqueadero.getId())) {
            throw new BusinessException("La tarifa no es de este parqueadero", "ERR_TARIFA_OTRO_PARQUEADERO");
        }
        if (tipo == TipoSuscripcion.MENSUAL && tarifa.getPrecioMensualidad() == null) {
            throw new BusinessException("La tarifa no tiene precio_mensualidad configurado", "ERR_TARIFA_SIN_MENSUALIDAD");
        }
        if (tipo == TipoSuscripcion.PASE_DIA && tarifa.getPrecioPaseDia() == null) {
            throw new BusinessException("La tarifa no tiene precio_pase_dia configurado", "ERR_TARIFA_SIN_PASE_DIA");
        }
    }

    /** El job que las marca VENCIDA pasa cada hora: renovar no espera por él. */
    private void exigirVencida(Suscripcion anterior) {
        if (anterior.getFechaFin().isAfter(LocalDateTime.now())) throw duplicada(anterior.getTipo());
        anterior.setEstado(EstadoSuscripcion.VENCIDA);
        suscripcionRepo.flush();
    }

    /** Bloquea el punto: dos ventas a la vez del mismo se comprueban de una en una. */
    private PuntoParqueo puntoLibre(Long puntoId, Parqueadero parqueadero) {
        PuntoParqueo punto = puntoParqueoRepo.findByIdForUpdate(puntoId)
                .orElseThrow(() -> new ResourceNotFoundException("PuntoParqueo", puntoId));
        if (!punto.parqueadero().getId().equals(parqueadero.getId())) {
            throw new BusinessException("El punto reservado no pertenece al parqueadero", "ERR_PUNTO_OTRO_PARQUEADERO");
        }
        suscripcionRepo.findActivaByPuntoReservado(puntoId).ifPresent(otra -> {
            throw new BusinessException("El punto ya esta reservado por la suscripcion #" + otra.getId(),
                    "ERR_PUNTO_RESERVADO_OCUPADO");
        });
        return punto;
    }

    static LocalDateTime fin(LocalDateTime inicio, TipoSuscripcion tipo) {
        return switch (tipo) {
            case MENSUAL -> inicio.plusDays(DIAS_MENSUALIDAD);
            case PASE_DIA -> inicio.plusHours(HORAS_PASE_DIA);
            case ABONO_PREPAGO -> inicio.plusDays(DIAS_VIGENCIA_ABONO);
        };
    }

    private static BusinessException duplicada(TipoSuscripcion tipo) {
        return new BusinessException("El vehiculo ya tiene una suscripcion " + tipo + " ACTIVA en este parqueadero",
                "ERR_SUSCRIPCION_DUPLICADA");
    }
}
