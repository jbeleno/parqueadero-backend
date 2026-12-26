package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.parking.dto.SeccionDTO;
import com.usco.parqueaderos_api.parking.entity.Nivel;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.entity.Seccion;
import com.usco.parqueaderos_api.parking.repository.NivelRepository;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.parking.repository.SeccionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class SeccionService {

    private final SeccionRepository seccionRepository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final NivelRepository nivelRepository;
    private final EstadoRepository estadoRepository;
    private final ArchivadoSinCarros archivadoSinCarros;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<SeccionDTO> findAll() {
        return seccionRepository.findAll(acceso.<Seccion>visibles("parqueadero"), Sort.by("id")).stream()
                .map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public SeccionDTO findById(Long id) {
        Seccion seccion = porId(seccionRepository, "Seccion", id);
        acceso.exigirLectura(seccion.getParqueadero());
        return toDTO(seccion);
    }

    @Transactional
    public SeccionDTO save(SeccionDTO dto) {
        return guardar(new Seccion(), dto);
    }

    @Transactional
    public SeccionDTO update(Long id, SeccionDTO dto) {
        Seccion seccion = gestionable(id);
        return archivadoSinCarros.exigir(seccion.getParqueadero().getId(), () -> guardar(seccion, dto));
    }

    /** Baja lógica: pasa a ARCHIVADO. */
    @Transactional
    public void archivar(Long id) {
        Seccion seccion = gestionable(id);
        archivadoSinCarros.exigir(seccion.getParqueadero().getId(), () -> seccion.pasarA(estadoRepository.archivado()));
    }

    private Seccion gestionable(Long id) {
        Seccion seccion = porId(seccionRepository, "Seccion", id);
        acceso.exigirGestion(seccion.getParqueadero());
        return seccion;
    }

    private SeccionDTO guardar(Seccion seccion, SeccionDTO dto) {
        Parqueadero destino = porId(parqueaderoRepository, "Parqueadero", dto.getParqueaderoId());
        Nivel nivel = porId(nivelRepository, "Nivel", dto.getNivelId());
        acceso.exigirGestion(destino);
        acceso.exigirGestion(nivel.getParqueadero());
        seccion.setNombre(dto.getNombre());
        seccion.setAcronimo(dto.getAcronimo());
        seccion.setDescripcion(dto.getDescripcion());
        seccion.setParqueadero(destino);
        seccion.setNivel(nivel);
        seccion.pasarA(porId(estadoRepository, "Estado", dto.getEstadoId()));
        return toDTO(seccionRepository.save(seccion));
    }

    private SeccionDTO toDTO(Seccion seccion) {
        SeccionDTO dto = new SeccionDTO();
        dto.setId(seccion.getId());
        dto.setNombre(seccion.getNombre());
        dto.setAcronimo(seccion.getAcronimo());
        dto.setDescripcion(seccion.getDescripcion());
        dto.setParqueaderoId(seccion.getParqueadero().getId());
        dto.setParqueaderoNombre(seccion.getParqueadero().getNombre());
        dto.setNivelId(seccion.getNivel().getId());
        dto.setNivelNombre(seccion.getNivel().getNombre());
        dto.setEstadoId(seccion.getEstado().getId());
        dto.setEstadoNombre(seccion.getEstado().getNombre());
        return dto;
    }
}
