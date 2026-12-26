package com.usco.parqueaderos_api.config.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.config.entity.EmpresaValidacionCampo;
import com.usco.parqueaderos_api.config.service.EmpresaValidacionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Configuración de la empresa")
@RestController
@RequestMapping("/api/empresa-validaciones")
@RequiredArgsConstructor
public class EmpresaValidacionController {

    private final EmpresaValidacionService service;

    @GetMapping
    public ApiResponse<List<EmpresaValidacionCampo>> mias() {
        return ApiResponse.ok(service.deMiEmpresa(), "Validaciones por campo");
    }

    @GetMapping("/{entidad}")
    public ApiResponse<List<EmpresaValidacionCampo>> porEntidad(@PathVariable String entidad) {
        return ApiResponse.ok(service.deMiEmpresa(entidad), "Validaciones de " + entidad);
    }

    @PutMapping
    public ApiResponse<EmpresaValidacionCampo> guardar(@RequestBody EmpresaValidacionCampo regla) {
        if (regla.getEntidad() == null || regla.getCampo() == null) {
            throw new BusinessException("entidad y campo son obligatorios", "ERR_MISSING_FIELDS");
        }
        return ApiResponse.ok(service.guardar(regla), "Validacion actualizada");
    }
}
