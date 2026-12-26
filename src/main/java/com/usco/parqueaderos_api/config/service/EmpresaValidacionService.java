package com.usco.parqueaderos_api.config.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.config.entity.EmpresaValidacionCampo;
import com.usco.parqueaderos_api.config.repository.EmpresaValidacionCampoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Reglas por campo que cada empresa define para sus formularios. */
@Service
@RequiredArgsConstructor
public class EmpresaValidacionService {

    private final EmpresaValidacionCampoRepository repository;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<EmpresaValidacionCampo> deMiEmpresa() {
        return repository.findByEmpresaIdAndActivaTrueOrderByEntidadAscCampoAsc(acceso.exigirMiEmpresaId());
    }

    @Transactional(readOnly = true)
    public List<EmpresaValidacionCampo> deMiEmpresa(String entidad) {
        return repository.findByEmpresaIdAndEntidadAndActivaTrueOrderByCampoAsc(acceso.exigirMiEmpresaId(), entidad);
    }

    @Transactional
    public EmpresaValidacionCampo guardar(EmpresaValidacionCampo pedida) {
        acceso.exigirAdministrador();
        Long empresaId = acceso.exigirMiEmpresaId();
        EmpresaValidacionCampo regla = repository
                .findByEmpresaIdAndEntidadAndCampo(empresaId, pedida.getEntidad(), pedida.getCampo())
                .orElseGet(EmpresaValidacionCampo::new);
        BeanUtils.copyProperties(pedida, regla, "id", "empresaId", "fechaCreacion", "fechaActualizacion");
        regla.setEmpresaId(empresaId);
        regla.setActualizadoPorUsuarioId(acceso.miUsuarioId());
        return repository.save(regla);
    }
}
