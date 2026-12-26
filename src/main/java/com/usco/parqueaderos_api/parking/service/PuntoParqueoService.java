package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.catalog.repository.TipoPuntoParqueoRepository;
import com.usco.parqueaderos_api.parking.dto.PuntoParqueoDTO;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.entity.SubSeccion;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.parking.repository.SubSeccionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class PuntoParqueoService {

    private final PuntoParqueoRepository puntoParqueoRepository;
    private final SubSeccionRepository subSeccionRepository;
    private final TipoPuntoParqueoRepository tipoPuntoParqueoRepository;
    private final EstadoRepository estadoRepository;
    private final OcupacionPuntos ocupacion;
    private final ArchivadoSinCarros archivadoSinCarros;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<PuntoParqueoDTO> findAll() {
        return toDTOs(puntoParqueoRepository.findAll(
                acceso.<PuntoParqueo>visibles("subSeccion.seccion.parqueadero"), Sort.by("id")));
    }

    /** La distribución de un parqueadero es pública: un cliente la necesita para elegir dónde reservar. */
    @Transactional(readOnly = true)
    public List<PuntoParqueoDTO> findByParqueadero(Long parqueaderoId) {
        acceso.exigirAsignadoSiEsPersonal(parqueaderoId);
        return toDTOs(puntoParqueoRepository.findActiveByParqueaderoId(parqueaderoId));
    }

    @Transactional(readOnly = true)
    public PuntoParqueoDTO findById(Long id) {
        PuntoParqueo punto = porId(puntoParqueoRepository, "PuntoParqueo", id);
        acceso.exigirLectura(punto.parqueadero());
        return toDTO(punto);
    }

    @Transactional
    public PuntoParqueoDTO save(PuntoParqueoDTO dto) {
        return guardar(new PuntoParqueo(), dto);
    }

    @Transactional
    public PuntoParqueoDTO update(Long id, PuntoParqueoDTO dto) {
        return guardar(gestionable(id), dto);
    }

    /** Baja lógica: pasa a ARCHIVADO. */
    @Transactional
    public void archivar(Long id) {
        PuntoParqueo punto = gestionable(id);
        archivadoSinCarros.exigir(punto.parqueadero().getId(), () -> punto.pasarA(estadoRepository.archivado()));
    }

    private PuntoParqueo gestionable(Long id) {
        PuntoParqueo punto = porId(puntoParqueoRepository, "PuntoParqueo", id);
        acceso.exigirGestion(punto.parqueadero());
        return punto;
    }

    private PuntoParqueoDTO guardar(PuntoParqueo punto, PuntoParqueoDTO dto) {
        SubSeccion destino = porId(subSeccionRepository, "SubSeccion", dto.getSubSeccionId());
        acceso.exigirGestion(destino.parqueadero());
        punto.setNombre(dto.getNombre());
        punto.setAcronimo(dto.getAcronimo());
        punto.setDescripcion(dto.getDescripcion());
        punto.setSubSeccion(destino);
        punto.setTipoPuntoParqueo(porId(tipoPuntoParqueoRepository, "TipoPuntoParqueo", dto.getTipoPuntoParqueoId()));
        Estado estado = porId(estadoRepository, "Estado", dto.getEstadoId());
        return archivadoSinCarros.exigir(destino.parqueadero().getId(), () -> {
            punto.pasarA(estado);
            return toDTO(puntoParqueoRepository.save(punto));
        });
    }

    private PuntoParqueoDTO toDTO(PuntoParqueo punto) {
        return toDTOs(List.of(punto)).getFirst();
    }

    private List<PuntoParqueoDTO> toDTOs(List<PuntoParqueo> puntos) {
        Map<Long, OcupacionPuntos.Estado> estados = ocupacion.de(puntos.stream().map(PuntoParqueo::getId).toList());
        return puntos.stream().map(punto -> toDTO(punto, estados.get(punto.getId()))).toList();
    }

    private static PuntoParqueoDTO toDTO(PuntoParqueo punto, OcupacionPuntos.Estado ocupacion) {
        PuntoParqueoDTO dto = new PuntoParqueoDTO();
        dto.setId(punto.getId());
        dto.setNombre(punto.getNombre());
        dto.setAcronimo(punto.getAcronimo());
        dto.setDescripcion(punto.getDescripcion());
        dto.setSubSeccionId(punto.getSubSeccion().getId());
        dto.setSubSeccionNombre(punto.getSubSeccion().getNombre());
        dto.setTipoPuntoParqueoId(punto.getTipoPuntoParqueo().getId());
        dto.setTipoPuntoParqueoNombre(punto.getTipoPuntoParqueo().getNombre());
        dto.setEstadoId(punto.getEstado().getId());
        dto.setEstadoNombre(punto.getEstado().getNombre());
        dto.setEstadoOperativo(ocupacion.name());
        dto.setEstado(ocupacion.paraElCliente());
        return dto;
    }
}
