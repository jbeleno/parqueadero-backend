package com.usco.parqueaderos_api.report.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.report.entity.ReporteDefinicion;
import com.usco.parqueaderos_api.report.entity.ReporteEjecutado;
import com.usco.parqueaderos_api.report.service.ReporteParametrizableService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Reportes con su consulta guardada en la base, y el historial de quién los ejecutó. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReporteParametrizableController {

    private final ReporteParametrizableService service;

    @GetMapping("/reportes-parametrizables")
    public ResponseEntity<ApiResponse<List<ReporteDefinicion>>> listarDisponibles() {
        return ResponseEntity.ok(ApiResponse.ok(service.disponibles(), "Reportes disponibles"));
    }

    @PostMapping("/reportes-parametrizables/{clave}/ejecutar")
    public ResponseEntity<ApiResponse<Map<String, Object>>> ejecutar(
            @PathVariable String clave, @RequestBody(required = false) Map<String, Object> parametros) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.ejecutar(clave, parametros == null ? Map.of() : parametros), "Reporte ejecutado"));
    }

    /** Las 100 últimas ejecuciones de la empresa, o de todas para un SUPER_ADMIN sin empresa. */
    @GetMapping("/reportes-historial")
    public ResponseEntity<ApiResponse<List<ReporteEjecutado>>> historial() {
        return ResponseEntity.ok(ApiResponse.ok(service.historial(), "Ultimas 100 ejecuciones"));
    }
}
