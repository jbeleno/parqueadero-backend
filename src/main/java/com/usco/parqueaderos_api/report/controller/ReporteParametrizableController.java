package com.usco.parqueaderos_api.report.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.report.entity.ReporteDefinicion;
import com.usco.parqueaderos_api.report.entity.ReporteEjecutado;
import com.usco.parqueaderos_api.report.service.ReporteParametrizableService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Reportes con su consulta guardada en la base, y el historial de quién los ejecutó. */
@Tag(name = "Reportes")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReporteParametrizableController {

    private final ReporteParametrizableService service;

    /** Los reportes que puede ejecutar quien pregunta, con sus filtros. */
    @GetMapping("/reportes-parametrizables")
    public ApiResponse<List<ReporteDefinicion>> listarDisponibles() {
        return ApiResponse.ok(service.disponibles(), "Reportes disponibles");
    }

    /** Ejecuta un reporte. Los filtros que no vengan toman su valor por defecto. */
    @PostMapping("/reportes-parametrizables/{clave}/ejecutar")
    public ApiResponse<Map<String, Object>> ejecutar(
            @PathVariable String clave, @RequestBody(required = false) Map<String, Object> parametros) {
        return ApiResponse.ok(service.ejecutar(clave, parametros == null ? Map.of() : parametros), "Reporte ejecutado");
    }

    /** Las 100 últimas ejecuciones de la empresa, o de todas para un SUPER_ADMIN sin empresa. */
    @GetMapping("/reportes-historial")
    public ApiResponse<List<ReporteEjecutado>> historial() {
        return ApiResponse.ok(service.historial(), "Ultimas 100 ejecuciones");
    }
}
