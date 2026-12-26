package com.usco.parqueaderos_api.config.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.config.entity.EmpresaValidacionCampo;
import com.usco.parqueaderos_api.config.service.EmpresaValidacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/empresa-validaciones")
@RequiredArgsConstructor
public class EmpresaValidacionController {

    private final EmpresaValidacionService service;

    @GetMapping
    public ResponseEntity<ApiResponse<List<EmpresaValidacionCampo>>> mias() {
        return ResponseEntity.ok(ApiResponse.ok(service.deMiEmpresa(), "Validaciones por campo"));
    }

    @GetMapping("/{entidad}")
    public ResponseEntity<ApiResponse<List<EmpresaValidacionCampo>>> porEntidad(@PathVariable String entidad) {
        return ResponseEntity.ok(ApiResponse.ok(service.deMiEmpresa(entidad), "Validaciones de " + entidad));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<EmpresaValidacionCampo>> guardar(@RequestBody EmpresaValidacionCampo regla) {
        if (regla.getEntidad() == null || regla.getCampo() == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("entidad y campo son obligatorios"));
        }
        return ResponseEntity.ok(ApiResponse.ok(service.guardar(regla), "Validacion actualizada"));
    }
}
