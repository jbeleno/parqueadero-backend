package com.usco.parqueaderos_api.vehicle.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.billing.repository.FacturaRepository;
import com.usco.parqueaderos_api.catalog.repository.TipoVehiculoRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.DuplicateResourceException;
import com.usco.parqueaderos_api.reservation.repository.ReservaRepository;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import com.usco.parqueaderos_api.user.repository.PersonaRepository;
import com.usco.parqueaderos_api.vehicle.dto.VehiculoDTO;
import com.usco.parqueaderos_api.vehicle.entity.Placa;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import com.usco.parqueaderos_api.vehicle.repository.VehiculoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class VehiculoService {

    private final VehiculoRepository vehiculoRepository;
    private final PersonaRepository personaRepository;
    private final TipoVehiculoRepository tipoVehiculoRepository;
    private final TicketRepository ticketRepository;
    private final ReservaRepository reservaRepository;
    private final FacturaRepository facturaRepository;
    private final ControlAcceso acceso;

    /**
     * Un ADMIN ve los de todas las empresas para poder registrar a un visitante, salvo que pida solo los de la suya.
     * El personal ve los que han pasado por sus parqueaderos y un cliente, los suyos.
     */
    @Transactional(readOnly = true)
    public Page<VehiculoDTO> findAll(boolean soloMiEmpresa, boolean incluirArchivados, Pageable pagina) {
        Page<Vehiculo> vehiculos = switch (acceso.alcance()) {
            case TODO -> vehiculoRepository.findTodos(incluirArchivados, pagina);
            case EMPRESA -> soloMiEmpresa
                    ? vehiculoRepository.findByActividadEnEmpresa(acceso.miEmpresaId(), incluirArchivados, pagina)
                    : vehiculoRepository.findTodos(incluirArchivados, pagina);
            case PARQUEADEROS -> vehiculoRepository.findByActividadEnParqueaderos(acceso.misParqueaderos(), incluirArchivados, pagina);
            case PROPIO -> vehiculoRepository.findDePersona(acceso.miPersonaId(), incluirArchivados, pagina);
        };
        return vehiculos.map(VehiculoService::toDTO);
    }

    @Transactional(readOnly = true)
    public VehiculoDTO findById(Long id) {
        return toDTO(accesible(id));
    }

    @Transactional
    @Auditable(tabla = "vehiculo", accion = "CREATE")
    public VehiculoDTO save(VehiculoDTO dto) {
        return guardar(new Vehiculo(), dto);
    }

    @Transactional
    @Auditable(tabla = "vehiculo", accion = "UPDATE")
    public VehiculoDTO update(Long id, VehiculoDTO dto) {
        return guardar(editable(id), dto);
    }

    @Transactional
    @Auditable(tabla = "vehiculo", accion = "ARCHIVAR")
    public VehiculoDTO archivar(Long id) {
        Vehiculo vehiculo = editable(id);
        exigirFuera(vehiculo);
        vehiculo.setActivo(false);
        vehiculo.setArchivadoEn(LocalDateTime.now());
        return toDTO(vehiculo);
    }

    @Transactional
    @Auditable(tabla = "vehiculo", accion = "DESARCHIVAR")
    public VehiculoDTO desarchivar(Long id) {
        Vehiculo vehiculo = editable(id);
        vehiculo.setActivo(true);
        vehiculo.setArchivadoEn(null);
        return toDTO(vehiculo);
    }

    /** Solo se borra el que nunca se usó; con historial hay que archivarlo. */
    @Transactional
    @Auditable(tabla = "vehiculo", accion = "DELETE_FISICO")
    public void delete(Long id) {
        Vehiculo vehiculo = editable(id);
        long tickets = ticketRepository.countByVehiculoId(id);
        long reservas = reservaRepository.countByVehiculoId(id);
        long facturas = facturaRepository.countByVehiculoId(id);
        if (tickets + reservas + facturas > 0) {
            throw new BusinessException("No se puede eliminar el vehiculo: tiene historial (" + tickets + " tickets, "
                    + reservas + " reservas, " + facturas + " facturas). Reasigne o archive el dato.",
                    "ERR_VEHICULO_CON_HISTORIAL");
        }
        vehiculoRepository.delete(vehiculo);
    }

    private Vehiculo accesible(Long id) {
        Vehiculo vehiculo = porId(vehiculoRepository, "Vehiculo", id);
        acceso.exigirVehiculoPropioSiEsCliente(vehiculo);
        if (acceso.alcance() == Alcance.PARQUEADEROS && !acceso.miPersonaId().equals(vehiculo.idPersona())
                && !vehiculoRepository.tuvoActividadEn(id, acceso.misParqueaderos())) {
            throw new AccessDeniedException("Vehiculo sin actividad en tus parqueaderos");
        }
        return vehiculo;
    }

    /** Un ADMIN los ve todos, pero solo cambia los que han pasado por su empresa o no han pasado por ninguna. */
    private Vehiculo editable(Long id) {
        Vehiculo vehiculo = accesible(id);
        if (acceso.alcance() == Alcance.EMPRESA && !vehiculoRepository.tuvoActividadEnEmpresa(id, acceso.miEmpresaId())
                && ticketRepository.countByVehiculoId(id) + reservaRepository.countByVehiculoId(id) > 0) {
            throw new AccessDeniedException("Vehiculo de otra empresa");
        }
        return vehiculo;
    }

    /** Con el carro dentro, la cámara de salida lo busca por la placa con la que entró. */
    private void exigirFuera(Vehiculo vehiculo) {
        if (ticketRepository.existsByVehiculoIdAndEstado(vehiculo.getId(), Ticket.EN_CURSO)) {
            throw new BusinessException("El vehículo está dentro de un parqueadero: tiene un ticket EN_CURSO", "ERR_VEHICULO_EN_CURSO");
        }
    }

    /** Si otra ficha ya tenía la misma placa escrita de otra forma, las dos siguen como están. */
    private void ponerPlaca(Vehiculo vehiculo, String texto) {
        String placa = Placa.normalizar(texto);
        if (placa.isEmpty()) throw new BusinessException("La placa necesita letras o números", "ERR_MISSING_FIELDS");
        boolean cambia = !placa.equals(Placa.normalizar(vehiculo.getPlaca()));
        if (cambia && vehiculo.getId() != null && acceso.alcance() == Alcance.PROPIO) exigirFuera(vehiculo);
        if (!vehiculoRepository.otraTieneLaPlaca(placa, vehiculo.getId() == null ? 0 : vehiculo.getId())) {
            vehiculo.setPlaca(placa);
        } else if (cambia) {
            throw new DuplicateResourceException("Ya existe un vehículo con la placa: " + texto);
        }
    }

    private VehiculoDTO guardar(Vehiculo vehiculo, VehiculoDTO dto) {
        ponerPlaca(vehiculo, dto.getPlaca());
        if (dto.getPersonaId() != null) {
            vehiculo.setPersona(porId(personaRepository, "Persona", dto.getPersonaId()));
            acceso.exigirVehiculoPropioSiEsCliente(vehiculo);
        }
        vehiculo.setTipoVehiculo(porId(tipoVehiculoRepository, "TipoVehiculo", dto.getTipoVehiculoId()));
        vehiculo.setColor(dto.getColor());
        return toDTO(vehiculoRepository.save(vehiculo));
    }

    private static VehiculoDTO toDTO(Vehiculo vehiculo) {
        VehiculoDTO dto = new VehiculoDTO();
        dto.setId(vehiculo.getId());
        dto.setPlaca(vehiculo.getPlaca());
        dto.setColor(vehiculo.getColor());
        dto.setTipoVehiculoId(vehiculo.getTipoVehiculo().getId());
        dto.setTipoVehiculoNombre(vehiculo.getTipoVehiculo().getNombre());
        if (vehiculo.getPersona() != null) {
            dto.setPersonaId(vehiculo.getPersona().getId());
            dto.setPersonaNombre(vehiculo.getPersona().nombreCompleto());
            dto.setPersonaDocumento(vehiculo.getPersona().getNumeroDocumento());
        }
        dto.setActivo(!Boolean.FALSE.equals(vehiculo.getActivo()));
        dto.setEsVisitante(Boolean.TRUE.equals(vehiculo.getEsVisitante()));
        dto.setUltimaActividad(vehiculo.getUltimaActividad());
        dto.setArchivadoEn(vehiculo.getArchivadoEn());
        return dto;
    }
}
