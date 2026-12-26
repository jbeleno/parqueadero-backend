package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.parking.dto.EmpresaDTO;
import com.usco.parqueaderos_api.parking.entity.Empresa;
import com.usco.parqueaderos_api.parking.repository.EmpresaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class EmpresaService {

    private final EmpresaRepository empresaRepository;
    private final EstadoRepository estadoRepository;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<EmpresaDTO> findAll() {
        if (acceso.alcance() == Alcance.TODO) {
            return empresaRepository.findByEstadoNombreNot("ARCHIVADO").stream().map(this::toDTO).toList();
        }
        Long miEmpresa = acceso.miEmpresaId();
        if (miEmpresa == null) return List.of();
        return empresaRepository.findById(miEmpresa).stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public EmpresaDTO findById(Long id) {
        return toDTO(accesible(id));
    }

    @Transactional
    public EmpresaDTO save(EmpresaDTO dto) {
        return guardar(new Empresa(), dto);
    }

    @Transactional
    public EmpresaDTO update(Long id, EmpresaDTO dto) {
        return guardar(accesible(id), dto);
    }

    /** Baja lógica: pasa a ARCHIVADO. */
    @Transactional
    public void archivar(Long id) {
        accesible(id).archivar(estadoRepository.archivado());
    }

    private Empresa accesible(Long id) {
        Empresa empresa = porId(empresaRepository, "Empresa", id);
        acceso.exigirEmpresa(empresa.getId());
        return empresa;
    }

    private EmpresaDTO guardar(Empresa empresa, EmpresaDTO dto) {
        if (acceso.alcance() != Alcance.TODO && Empresa.esNombrePublico(dto.getNombre())
                && !Empresa.esNombrePublico(empresa.getNombre())) {
            throw new BusinessException("Ese nombre está reservado", "ERR_NOMBRE_RESERVADO");
        }
        empresa.setNombre(dto.getNombre());
        empresa.setDescripcion(dto.getDescripcion());
        empresa.setEstado(porId(estadoRepository, "Estado", dto.getEstadoId()));
        return toDTO(empresa.getId() == null ? empresaRepository.crear(empresa) : empresaRepository.save(empresa));
    }

    private EmpresaDTO toDTO(Empresa empresa) {
        EmpresaDTO dto = new EmpresaDTO();
        dto.setId(empresa.getId());
        dto.setNombre(empresa.getNombre());
        dto.setDescripcion(empresa.getDescripcion());
        if (empresa.getEstado() != null) {
            dto.setEstadoId(empresa.getEstado().getId());
            dto.setEstadoNombre(empresa.getEstado().getNombre());
        }
        return dto;
    }
}
