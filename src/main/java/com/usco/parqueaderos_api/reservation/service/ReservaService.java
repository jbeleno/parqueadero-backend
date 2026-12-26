package com.usco.parqueaderos_api.reservation.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.reservation.dto.ReservaDTO;
import com.usco.parqueaderos_api.reservation.entity.Reserva;
import com.usco.parqueaderos_api.reservation.event.ReservaCanceladaEvent;
import com.usco.parqueaderos_api.reservation.event.ReservaCreadaEvent;
import com.usco.parqueaderos_api.reservation.repository.ReservaRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import com.usco.parqueaderos_api.vehicle.repository.VehiculoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;
import static com.usco.parqueaderos_api.common.util.Filtro.siViene;

@Service
@RequiredArgsConstructor
public class ReservaService {

    private static final String PENDIENTE = "PENDIENTE";
    private static final String CONFIRMADA = "CONFIRMADA";
    private static final String CANCELADA = "CANCELADA";
    /** Estados en los que la reserva ocupa su punto durante su horario. */
    private static final Set<String> VIGENTES = Set.of(PENDIENTE, CONFIRMADA);

    private final ReservaRepository reservaRepository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final PuntoParqueoRepository puntoParqueoRepository;
    private final UsuarioRepository usuarioRepository;
    private final VehiculoRepository vehiculoRepository;
    private final ApplicationEventPublisher eventos;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public Page<ReservaDTO> findAll(Long parqueaderoId, String estado, Pageable pagina) {
        return reservaRepository.findAll(
                acceso.<Reserva>visiblesOMias("parqueadero", "usuario.id", acceso::miUsuarioId)
                        .and(siViene("parqueadero.id", parqueaderoId)).and(siViene("estado", estado)), pagina)
                .map(ReservaService::toDTO);
    }

    @Transactional(readOnly = true)
    public ReservaDTO findById(Long id) {
        return toDTO(accesible(id));
    }

    @Transactional
    public ReservaDTO save(ReservaDTO dto) {
        Reserva reserva = new Reserva();
        rellenar(reserva, dto);
        String pedido = normalizado(dto.getEstado());
        reserva.setEstado(pedido == null || esCliente() ? PENDIENTE : pedido);
        exigirPuntoSinSolape(reserva);
        Reserva guardada = reservaRepository.save(reserva);
        eventos.publishEvent(new ReservaCreadaEvent(this, guardada.getId(), guardada.getUsuario().getId(),
                guardada.getParqueadero().getId()));
        return toDTO(guardada);
    }

    @Transactional
    public ReservaDTO update(Long id, ReservaDTO dto) {
        Reserva reserva = accesible(id);
        rellenar(reserva, dto);
        cambiarEstado(reserva, normalizado(dto.getEstado()));
        exigirPuntoSinSolape(reserva);
        return toDTO(reserva);
    }

    @Transactional
    public void delete(Long id) {
        Reserva reserva = accesible(id);
        reservaRepository.delete(reserva);
        avisarPuntoLibre(reserva);
    }

    private Reserva accesible(Long id) {
        Reserva reserva = porId(reservaRepository, "Reserva", id);
        acceso.exigirGestionOCuenta(reserva.getParqueadero(), reserva.getUsuario().getId());
        return reserva;
    }

    /** Quien opera el parqueadero mueve la reserva a cualquier estado; un cliente solo cancela la suya. */
    private void cambiarEstado(Reserva reserva, String nuevo) {
        String anterior = reserva.getEstado();
        if (nuevo == null || nuevo.equals(anterior)) return;
        if (!nuevo.equals(CANCELADA)) acceso.exigirGestion(reserva.getParqueadero());

        reserva.setEstado(nuevo);
        if (nuevo.equals(CONFIRMADA)) reserva.setConfirmadaEn(LocalDateTime.now());
        if (nuevo.equals(CANCELADA)) {
            reserva.setCanceladaEn(LocalDateTime.now());
            reserva.setCanceladaPorUsuarioId(acceso.miUsuarioId());
        }
        if (VIGENTES.contains(anterior) && !VIGENTES.contains(nuevo)) avisarPuntoLibre(reserva);
    }

    private void rellenar(Reserva reserva, ReservaDTO dto) {
        Parqueadero parqueadero = porId(parqueaderoRepository, "Parqueadero", dto.getParqueaderoId());
        Vehiculo vehiculo = porId(vehiculoRepository, "Vehiculo", dto.getVehiculoId());
        acceso.exigirGestionOCuenta(parqueadero, dto.getUsuarioId());
        acceso.exigirVehiculoPropioSiEsCliente(vehiculo);
        reserva.setParqueadero(parqueadero);
        reserva.setVehiculo(vehiculo);
        reserva.setUsuario(porId(usuarioRepository, "Usuario", dto.getUsuarioId()));
        reserva.setFechaHoraInicio(dto.getFechaHoraInicio());
        reserva.setFechaHoraFin(dto.getFechaHoraFin());
        if (dto.getPuntoParqueoId() != null) {
            PuntoParqueo punto = punto(dto.getPuntoParqueoId(), parqueadero);
            if (punto.archivado() && !esElSuyo(reserva, punto)) {
                throw new BusinessException("El punto de parqueo esta archivado", "ERR_INVALID_STATE");
            }
            reserva.setPuntoParqueo(punto);
        } else if (reserva.getPuntoParqueo() != null
                && !reserva.getPuntoParqueo().parqueadero().getId().equals(parqueadero.getId())) {
            reserva.setPuntoParqueo(null);
        }
    }

    private static boolean esElSuyo(Reserva reserva, PuntoParqueo punto) {
        return reserva.getPuntoParqueo() != null && reserva.getPuntoParqueo().getId().equals(punto.getId());
    }

    /** Bloquea el punto: dos reservas a la vez sobre él se comprueban de una en una. */
    private PuntoParqueo punto(Long id, Parqueadero parqueadero) {
        PuntoParqueo punto = puntoParqueoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("PuntoParqueo", id));
        if (!punto.parqueadero().getId().equals(parqueadero.getId())) {
            throw new BusinessException("El punto no es de este parqueadero", "ERR_PUNTO_OTRO_PARQUEADERO");
        }
        return punto;
    }

    private void exigirPuntoSinSolape(Reserva reserva) {
        if (reserva.getPuntoParqueo() == null || !VIGENTES.contains(reserva.getEstado())) return;
        if (reservaRepository.haySolape(reserva.getPuntoParqueo().getId(), reserva.getFechaHoraInicio(),
                reserva.getFechaHoraFin(), VIGENTES, reserva.getId() == null ? 0L : reserva.getId())) {
            throw new BusinessException("El punto ya está reservado en ese horario", "ERR_RESERVA_SOLAPADA");
        }
    }

    private void avisarPuntoLibre(Reserva reserva) {
        eventos.publishEvent(new ReservaCanceladaEvent(this, reserva.getId(), reserva.getUsuario().getId(),
                reserva.getParqueadero().getId(),
                reserva.getPuntoParqueo() == null ? null : reserva.getPuntoParqueo().getId()));
    }

    private boolean esCliente() {
        return acceso.alcance() == Alcance.PROPIO;
    }

    private static String normalizado(String estado) {
        return estado == null ? null : estado.toUpperCase(Locale.ROOT);
    }

    private static ReservaDTO toDTO(Reserva reserva) {
        ReservaDTO dto = new ReservaDTO();
        dto.setId(reserva.getId());
        dto.setFechaHoraInicio(reserva.getFechaHoraInicio());
        dto.setFechaHoraFin(reserva.getFechaHoraFin());
        dto.setEstado(reserva.getEstado());
        dto.setUsuarioId(reserva.getUsuario().getId());
        dto.setUsuarioNombre(reserva.getUsuario().getCorreo());
        dto.setVehiculoId(reserva.getVehiculo().getId());
        dto.setVehiculoPlaca(reserva.getVehiculo().getPlaca());
        dto.setParqueaderoId(reserva.getParqueadero().getId());
        dto.setParqueaderoNombre(reserva.getParqueadero().getNombre());
        if (reserva.getPuntoParqueo() != null) {
            dto.setPuntoParqueoId(reserva.getPuntoParqueo().getId());
            dto.setPuntoParqueoNombre(reserva.getPuntoParqueo().getNombre());
        }
        return dto;
    }
}
