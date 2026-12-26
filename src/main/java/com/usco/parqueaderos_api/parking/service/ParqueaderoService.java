package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.catalog.repository.TipoParqueaderoRepository;
import com.usco.parqueaderos_api.location.repository.CiudadRepository;
import com.usco.parqueaderos_api.parking.dto.DisponibilidadDTO;
import com.usco.parqueaderos_api.parking.dto.ParqueaderoDTO;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.EmpresaRepository;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import static com.usco.parqueaderos_api.auth.acceso.Alcance.EMPRESA;
import static com.usco.parqueaderos_api.auth.acceso.Alcance.PROPIO;
import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class ParqueaderoService {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final ParqueaderoRepository parqueaderoRepository;
    private final CiudadRepository ciudadRepository;
    private final EmpresaRepository empresaRepository;
    private final TipoParqueaderoRepository tipoParqueaderoRepository;
    private final EstadoRepository estadoRepository;
    private final DisponibilidadService disponibilidadService;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<ParqueaderoDTO> findAll() {
        return toDTOs(parqueaderoRepository.findAll(acceso.<Parqueadero>visibles(""), Sort.by("id")));
    }

    /** Dónde puede reservar quien pregunta: los de la empresa «Público» y los de la suya. */
    @Transactional(readOnly = true)
    public List<ParqueaderoDTO> findPublicos() {
        if (acceso.alcance() == PROPIO || acceso.alcance() == EMPRESA) {
            return toDTOs(parqueaderoRepository.findPublicosYDeMiEmpresa(acceso.miEmpresaId()));
        }
        return findAll();
    }

    @Transactional(readOnly = true)
    public ParqueaderoDTO findById(Long id) {
        Parqueadero parqueadero = porId(parqueaderoRepository, "Parqueadero", id);
        acceso.exigirLectura(parqueadero);
        return toDTO(parqueadero);
    }

    List<ParqueaderoDTO> findByIds(List<Long> ids) {
        return toDTOs(parqueaderoRepository.findAll((fila, consulta, cb) -> fila.get("id").in(ids), Sort.by("id")));
    }

    @Transactional
    public ParqueaderoDTO save(ParqueaderoDTO dto) {
        return guardar(new Parqueadero(), dto);
    }

    @Transactional
    public ParqueaderoDTO update(Long id, ParqueaderoDTO dto) {
        Parqueadero parqueadero = porId(parqueaderoRepository, "Parqueadero", id);
        acceso.exigirGestion(parqueadero);
        return guardar(parqueadero, dto);
    }

    private ParqueaderoDTO guardar(Parqueadero parqueadero, ParqueaderoDTO dto) {
        acceso.exigirEmpresa(dto.getEmpresaId());
        parqueadero.setNombre(dto.getNombre());
        parqueadero.setDireccion(dto.getDireccion());
        parqueadero.setTelefono(dto.getTelefono());
        parqueadero.setLatitud(dto.getLatitud());
        parqueadero.setLongitud(dto.getLongitud());
        parqueadero.setAltitud(dto.getAltitud());
        parqueadero.setNumeroPuntosParqueo(dto.getNumeroPuntosParqueo());
        parqueadero.setZonaHoraria(dto.getZonaHoraria());
        parqueadero.setTiempoGraciaMinutos(dto.getTiempoGraciaMinutos());
        parqueadero.setModoCobro(dto.getModoCobro());
        if (dto.getHoraInicio() != null) parqueadero.setHoraInicio(LocalTime.parse(dto.getHoraInicio()));
        if (dto.getHoraFin() != null) parqueadero.setHoraFin(LocalTime.parse(dto.getHoraFin()));
        parqueadero.setCiudad(porId(ciudadRepository, "Ciudad", dto.getCiudadId()));
        parqueadero.setEmpresa(porId(empresaRepository, "Empresa", dto.getEmpresaId()));
        parqueadero.setTipoParqueadero(porId(tipoParqueaderoRepository, "TipoParqueadero", dto.getTipoParqueaderoId()));
        parqueadero.setEstado(porId(estadoRepository, "Estado", dto.getEstadoId()));
        return toDTO(parqueaderoRepository.save(parqueadero));
    }

    private ParqueaderoDTO toDTO(Parqueadero parqueadero) {
        return toDTOs(List.of(parqueadero)).getFirst();
    }

    private List<ParqueaderoDTO> toDTOs(List<Parqueadero> parqueaderos) {
        Map<Long, DisponibilidadDTO> disponibilidad = disponibilidadService.calcular(
                parqueaderos.stream().map(Parqueadero::getId).toList());
        return parqueaderos.stream().map(p -> toDTO(p, disponibilidad.get(p.getId()))).toList();
    }

    private static ParqueaderoDTO toDTO(Parqueadero parqueadero, DisponibilidadDTO disponibilidad) {
        ParqueaderoDTO dto = new ParqueaderoDTO();
        dto.setId(parqueadero.getId());
        dto.setNombre(parqueadero.getNombre());
        dto.setDireccion(parqueadero.getDireccion());
        dto.setTelefono(parqueadero.getTelefono());
        dto.setLatitud(parqueadero.getLatitud());
        dto.setLongitud(parqueadero.getLongitud());
        dto.setAltitud(parqueadero.getAltitud());
        dto.setNumeroPuntosParqueo(parqueadero.getNumeroPuntosParqueo());
        dto.setZonaHoraria(parqueadero.getZonaHoraria());
        dto.setTiempoGraciaMinutos(parqueadero.getTiempoGraciaMinutos());
        dto.setModoCobro(parqueadero.getModoCobro());
        if (parqueadero.getHoraInicio() != null) dto.setHoraInicio(parqueadero.getHoraInicio().format(HORA));
        if (parqueadero.getHoraFin() != null) dto.setHoraFin(parqueadero.getHoraFin().format(HORA));
        dto.setCiudadId(parqueadero.getCiudad().getId());
        dto.setCiudadNombre(parqueadero.getCiudad().getNombre());
        dto.setEmpresaId(parqueadero.getEmpresa().getId());
        dto.setEmpresaNombre(parqueadero.getEmpresa().getNombre());
        dto.setTipoParqueaderoId(parqueadero.getTipoParqueadero().getId());
        dto.setTipoParqueaderoNombre(parqueadero.getTipoParqueadero().getNombre());
        dto.setEstadoId(parqueadero.getEstado().getId());
        dto.setEstadoNombre(parqueadero.getEstado().getNombre());
        dto.setTotalPuntos(disponibilidad.getTotal());
        dto.setPuntosDisponibles(disponibilidad.getDisponibles());
        dto.setPuntosOcupados(disponibilidad.getOcupados());
        dto.setPuntosReservados(disponibilidad.getReservados());
        return dto;
    }
}
