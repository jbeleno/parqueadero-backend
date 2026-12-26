package com.usco.parqueaderos_api.config.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.config.entity.EmpresaConfig;
import com.usco.parqueaderos_api.config.repository.EmpresaConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Ajustes de cada empresa en pares clave y valor. */
@Service
@RequiredArgsConstructor
public class EmpresaConfigService {

    private final EmpresaConfigRepository repository;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<EmpresaConfig> deMiEmpresa() {
        return repository.findByEmpresaIdOrderByCategoriaAscClaveAsc(acceso.exigirMiEmpresaId());
    }

    @Transactional(readOnly = true)
    public List<EmpresaConfig> deEmpresa(Long empresaId) {
        acceso.exigirAdministrador();
        acceso.exigirEmpresa(empresaId);
        return repository.findByEmpresaIdOrderByCategoriaAscClaveAsc(empresaId);
    }

    @Transactional
    public EmpresaConfig guardar(String clave, String valor) {
        acceso.exigirAdministrador();
        Long empresaId = acceso.exigirMiEmpresaId();
        EmpresaConfig ajuste = repository.findByEmpresaIdAndClave(empresaId, clave).orElseGet(() -> {
            EmpresaConfig nuevo = new EmpresaConfig();
            nuevo.setEmpresaId(empresaId);
            nuevo.setClave(clave);
            return nuevo;
        });
        ajuste.setValor(valor);
        ajuste.setActualizadoPorUsuarioId(acceso.miUsuarioId());
        return repository.save(ajuste);
    }
}
