package com.usco.parqueaderos_api.billing.controller;

import com.usco.parqueaderos_api.billing.dto.ResolucionDianDTO;
import com.usco.parqueaderos_api.billing.service.ResolucionDianService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Las resoluciones de facturación de cada parqueadero. Puede tener varias, pero solo la principal numera facturas. */
@Tag(name = "Resoluciones DIAN")
@RestController
@RequestMapping("/api/resoluciones-dian")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
public class ResolucionDianController {

    private final ResolucionDianService service;

    /** Todas las NO archivadas del parqueadero (para el SELECT del front). */
    @GetMapping("/parqueadero/{parqueaderoId}")
    public ApiResponse<List<ResolucionDianDTO>> listar(@PathVariable Long parqueaderoId) {
        return ApiResponse.ok(service.listarPorParqueadero(parqueaderoId));
    }

    /** La resolución con la que se numeran las facturas de ese parqueadero. */
    @GetMapping("/parqueadero/{parqueaderoId}/principal")
    public ApiResponse<ResolucionDianDTO> principal(@PathVariable Long parqueaderoId) {
        return ApiResponse.ok(service.findPrincipal(parqueaderoId));
    }

    @GetMapping("/{id}")
    public ApiResponse<ResolucionDianDTO> getById(@PathVariable Long id) {
        return ApiResponse.ok(service.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ResolucionDianDTO> crear(@Valid @RequestBody ResolucionDianDTO dto) {
        return ApiResponse.ok(service.crear(dto), "Resolucion DIAN registrada");
    }

    @PutMapping("/{id}")
    public ApiResponse<ResolucionDianDTO> actualizar(@PathVariable Long id, @Valid @RequestBody ResolucionDianDTO dto) {
        return ApiResponse.ok(service.actualizar(id, dto));
    }

    /** Numera las próximas facturas con esta resolución. La que lo hacía deja de ser la principal. */
    @PatchMapping("/{id}/marcar-principal")
    public ApiResponse<ResolucionDianDTO> marcarPrincipal(@PathVariable Long id) {
        return ApiResponse.ok(service.marcarPrincipal(id), "Resolucion marcada como principal");
    }

    /** La retira. Si era la principal, el parqueadero se queda sin ninguna. */
    @PatchMapping("/{id}/archivar")
    public ApiResponse<ResolucionDianDTO> archivar(@PathVariable Long id, @RequestParam String motivo) {
        return ApiResponse.ok(service.archivar(id, motivo), "Resolucion archivada");
    }
}
