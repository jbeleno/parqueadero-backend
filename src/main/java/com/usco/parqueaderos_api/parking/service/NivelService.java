package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.parking.dto.NivelDTO;
import com.usco.parqueaderos_api.parking.entity.Nivel;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.NivelRepository;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class NivelService {

    private final NivelRepository nivelRepository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final EstadoRepository estadoRepository;
    private final ArchivadoSinCarros archivadoSinCarros;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<NivelDTO> findAll() {
        return listar(acceso.visibles("parqueadero"));
    }

    @Transactional(readOnly = true)
    public List<NivelDTO> findByParqueadero(Long parqueaderoId) {
        acceso.exigirAsignadoSiEsPersonal(parqueaderoId);
        return listar(acceso.<Nivel>visibles("parqueadero").and(
                (nivel, consulta, cb) -> cb.equal(nivel.get("parqueadero").get("id"), parqueaderoId)));
    }

    @Transactional(readOnly = true)
    public NivelDTO findById(Long id) {
        Nivel nivel = porId(nivelRepository, "Nivel", id);
        acceso.exigirLectura(nivel.getParqueadero());
        return toDTO(nivel);
    }

    @Transactional
    public NivelDTO save(NivelDTO dto) {
        return guardar(new Nivel(), dto);
    }

    @Transactional
    public NivelDTO update(Long id, NivelDTO dto) {
        Nivel nivel = gestionable(id);
        return archivadoSinCarros.exigir(nivel.getParqueadero().getId(), () -> guardar(nivel, dto));
    }

    /** Baja lógica: pasa a ARCHIVADO. */
    @Transactional
    public void archivar(Long id) {
        Nivel nivel = gestionable(id);
        archivadoSinCarros.exigir(nivel.getParqueadero().getId(), () -> nivel.pasarA(estadoRepository.archivado()));
    }

    private List<NivelDTO> listar(Specification<Nivel> filtro) {
        return nivelRepository.findAll(filtro, Sort.by("id")).stream().map(this::toDTO).toList();
    }

    private Nivel gestionable(Long id) {
        Nivel nivel = porId(nivelRepository, "Nivel", id);
        acceso.exigirGestion(nivel.getParqueadero());
        return nivel;
    }

    private NivelDTO guardar(Nivel nivel, NivelDTO dto) {
        Parqueadero destino = porId(parqueaderoRepository, "Parqueadero", dto.getParqueaderoId());
        acceso.exigirGestion(destino);
        nivel.setNombre(dto.getNombre());
        nivel.setParqueadero(destino);
        nivel.pasarA(porId(estadoRepository, "Estado", dto.getEstadoId()));
        return toDTO(nivelRepository.save(nivel));
    }

    private NivelDTO toDTO(Nivel nivel) {
        NivelDTO dto = new NivelDTO();
        dto.setId(nivel.getId());
        dto.setNombre(nivel.getNombre());
        dto.setParqueaderoId(nivel.getParqueadero().getId());
        dto.setParqueaderoNombre(nivel.getParqueadero().getNombre());
        dto.setEstadoId(nivel.getEstado().getId());
        dto.setEstadoNombre(nivel.getEstado().getNombre());
        return dto;
    }
}
