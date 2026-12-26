package com.usco.parqueaderos_api.config.controller;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.config.entity.EmpresaConfig;
import com.usco.parqueaderos_api.config.service.EmpresaConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/empresa-config")
@RequiredArgsConstructor
public class EmpresaConfigController {

    private final EmpresaConfigService service;
    private final ControlAcceso acceso;

    @GetMapping
    public ResponseEntity<ApiResponse<List<EmpresaConfig>>> mia() {
        List<EmpresaConfig> ajustes = service.deMiEmpresa();
        return ResponseEntity.ok(ApiResponse.ok(ajustes, "Configuracion de empresa " + acceso.miEmpresaId()));
    }

    @GetMapping("/{empresaId}")
    public ResponseEntity<ApiResponse<List<EmpresaConfig>>> deEmpresa(@PathVariable Long empresaId) {
        return ResponseEntity.ok(ApiResponse.ok(service.deEmpresa(empresaId), "Configuracion"));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<EmpresaConfig>> guardar(@RequestBody Map<String, String> cuerpo) {
        String clave = cuerpo.get("clave");
        if (clave == null || clave.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("clave es obligatoria"));
        }
        return ResponseEntity.ok(ApiResponse.ok(service.guardar(clave, cuerpo.get("valor")), "Configuracion actualizada"));
    }
}
