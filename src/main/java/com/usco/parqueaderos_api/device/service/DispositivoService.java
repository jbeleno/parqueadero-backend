package com.usco.parqueaderos_api.device.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.catalog.repository.TipoDispositivoRepository;
import com.usco.parqueaderos_api.device.dto.DispositivoDTO;
import com.usco.parqueaderos_api.device.entity.Dispositivo;
import com.usco.parqueaderos_api.device.repository.DispositivoRepository;
import com.usco.parqueaderos_api.parking.entity.SubSeccion;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.parking.repository.SubSeccionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class DispositivoService {

    private final DispositivoRepository dispositivoRepository;
    private final TipoDispositivoRepository tipoDispositivoRepository;
    private final EstadoRepository estadoRepository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final SubSeccionRepository subSeccionRepository;
    private final ControlAcceso acceso;

    /** Un cliente no: llevan la dirección de cada cámara y sensor. */
    @Transactional(readOnly = true)
    public List<DispositivoDTO> findAll() {
        acceso.exigirOperador();
        return dispositivoRepository.findAll(acceso.<Dispositivo>visibles("parqueadero"), Sort.by("id"))
                .stream().map(DispositivoService::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public DispositivoDTO findById(Long id) {
        Dispositivo dispositivo = porId(dispositivoRepository, "Dispositivo", id);
        acceso.exigirGestion(dispositivo.getParqueadero());
        return toDTO(dispositivo);
    }

    @Transactional
    public DispositivoDTO save(DispositivoDTO dto) {
        return guardar(new Dispositivo(), dto);
    }

    @Transactional
    public DispositivoDTO update(Long id, DispositivoDTO dto) {
        Dispositivo dispositivo = porId(dispositivoRepository, "Dispositivo", id);
        acceso.exigirGestion(dispositivo.getParqueadero());
        return guardar(dispositivo, dto);
    }

    @Transactional
    public void delete(Long id) {
        dispositivoRepository.delete(porId(dispositivoRepository, "Dispositivo", id));
    }

    private DispositivoDTO guardar(Dispositivo dispositivo, DispositivoDTO dto) {
        if (dto.getParqueaderoId() != null) {
            dispositivo.setParqueadero(porId(parqueaderoRepository, "Parqueadero", dto.getParqueaderoId()));
        }
        acceso.exigirGestion(dispositivo.getParqueadero());
        if (dto.getSubSeccionId() != null) {
            SubSeccion subSeccion = porId(subSeccionRepository, "SubSeccion", dto.getSubSeccionId());
            acceso.exigirGestion(subSeccion.parqueadero());
            dispositivo.setSubSeccion(subSeccion);
        }
        dispositivo.setNombre(dto.getNombre());
        dispositivo.setUrlEndpoint(dto.getUrlEndpoint());
        if (dto.getTipoDispositivoId() != null) {
            dispositivo.setTipoDispositivo(porId(tipoDispositivoRepository, "TipoDispositivo", dto.getTipoDispositivoId()));
        }
        if (dto.getEstadoId() != null) dispositivo.setEstado(porId(estadoRepository, "Estado", dto.getEstadoId()));
        return toDTO(dispositivoRepository.save(dispositivo));
    }

    private static DispositivoDTO toDTO(Dispositivo dispositivo) {
        DispositivoDTO dto = new DispositivoDTO();
        dto.setId(dispositivo.getId());
        dto.setNombre(dispositivo.getNombre());
        dto.setUrlEndpoint(dispositivo.getUrlEndpoint());
        dto.setTipoDispositivoId(dispositivo.getTipoDispositivo().getId());
        dto.setTipoDispositivoNombre(dispositivo.getTipoDispositivo().getNombre());
        dto.setEstadoId(dispositivo.getEstado().getId());
        dto.setEstadoNombre(dispositivo.getEstado().getNombre());
        dto.setParqueaderoId(dispositivo.getParqueadero().getId());
        dto.setParqueaderoNombre(dispositivo.getParqueadero().getNombre());
        if (dispositivo.getSubSeccion() != null) {
            dto.setSubSeccionId(dispositivo.getSubSeccion().getId());
            dto.setSubSeccionNombre(dispositivo.getSubSeccion().getNombre());
        }
        return dto;
    }
}
