package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.parking.dto.SubSeccionDTO;
import com.usco.parqueaderos_api.parking.entity.Seccion;
import com.usco.parqueaderos_api.parking.entity.SubSeccion;
import com.usco.parqueaderos_api.parking.repository.SeccionRepository;
import com.usco.parqueaderos_api.parking.repository.SubSeccionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class SubSeccionService {

    private final SubSeccionRepository subSeccionRepository;
    private final SeccionRepository seccionRepository;
    private final EstadoRepository estadoRepository;
    private final ArchivadoSinCarros archivadoSinCarros;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<SubSeccionDTO> findAll() {
        return subSeccionRepository.findAll(acceso.<SubSeccion>visibles("seccion.parqueadero"), Sort.by("id"))
                .stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public SubSeccionDTO findById(Long id) {
        SubSeccion subSeccion = porId(subSeccionRepository, "SubSeccion", id);
        acceso.exigirLectura(subSeccion.parqueadero());
        return toDTO(subSeccion);
    }

    @Transactional
    public SubSeccionDTO save(SubSeccionDTO dto) {
        return guardar(new SubSeccion(), dto);
    }

    @Transactional
    public SubSeccionDTO update(Long id, SubSeccionDTO dto) {
        SubSeccion subSeccion = gestionable(id);
        return archivadoSinCarros.exigir(subSeccion.parqueadero().getId(), () -> guardar(subSeccion, dto));
    }

    /** Baja lógica: pasa a ARCHIVADO. */
    @Transactional
    public void archivar(Long id) {
        SubSeccion subSeccion = gestionable(id);
        archivadoSinCarros.exigir(subSeccion.parqueadero().getId(), () -> subSeccion.pasarA(estadoRepository.archivado()));
    }

    private SubSeccion gestionable(Long id) {
        SubSeccion subSeccion = porId(subSeccionRepository, "SubSeccion", id);
        acceso.exigirGestion(subSeccion.parqueadero());
        return subSeccion;
    }

    private SubSeccionDTO guardar(SubSeccion subSeccion, SubSeccionDTO dto) {
        Seccion destino = porId(seccionRepository, "Seccion", dto.getSeccionId());
        acceso.exigirGestion(destino.getParqueadero());
        subSeccion.setNombre(dto.getNombre());
        subSeccion.setAcronimo(dto.getAcronimo());
        subSeccion.setDescripcion(dto.getDescripcion());
        subSeccion.setSeccion(destino);
        subSeccion.pasarA(porId(estadoRepository, "Estado", dto.getEstadoId()));
        return toDTO(subSeccionRepository.save(subSeccion));
    }

    private SubSeccionDTO toDTO(SubSeccion subSeccion) {
        SubSeccionDTO dto = new SubSeccionDTO();
        dto.setId(subSeccion.getId());
        dto.setNombre(subSeccion.getNombre());
        dto.setAcronimo(subSeccion.getAcronimo());
        dto.setDescripcion(subSeccion.getDescripcion());
        dto.setSeccionId(subSeccion.getSeccion().getId());
        dto.setSeccionNombre(subSeccion.getSeccion().getNombre());
        dto.setEstadoId(subSeccion.getEstado().getId());
        dto.setEstadoNombre(subSeccion.getEstado().getNombre());
        return dto;
    }
}
