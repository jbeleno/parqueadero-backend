package com.usco.parqueaderos_api.config.controller;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.config.entity.EmpresaConfig;
import com.usco.parqueaderos_api.config.service.EmpresaConfigService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Configuración de la empresa")
@RestController
@RequestMapping("/api/empresa-config")
@RequiredArgsConstructor
public class EmpresaConfigController {

    private final EmpresaConfigService service;
    private final ControlAcceso acceso;

    /** Los ajustes de la empresa de quien pregunta. */
    @GetMapping
    public ApiResponse<List<EmpresaConfig>> mia() {
        List<EmpresaConfig> ajustes = service.deMiEmpresa();
        return ApiResponse.ok(ajustes, "Configuracion de empresa " + acceso.miEmpresaId());
    }

    /** Los ajustes de una empresa. */
    @GetMapping("/{empresaId}")
    public ApiResponse<List<EmpresaConfig>> deEmpresa(@PathVariable Long empresaId) {
        return ApiResponse.ok(service.deEmpresa(empresaId), "Configuracion");
    }

    /** Guarda un ajuste: {"clave": …, "valor": …}. */
    @PutMapping
    public ApiResponse<EmpresaConfig> guardar(@RequestBody Map<String, String> cuerpo) {
        String clave = cuerpo.get("clave");
        if (clave == null || clave.isBlank()) {
            throw new BusinessException("clave es obligatoria", "ERR_MISSING_FIELDS");
        }
        return ApiResponse.ok(service.guardar(clave, cuerpo.get("valor")), "Configuracion actualizada");
    }
}
