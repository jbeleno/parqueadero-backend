package com.usco.parqueaderos_api.tariff.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.tariff.dto.TarifaFranjaDTO;
import com.usco.parqueaderos_api.tariff.service.TarifaFranjaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Tarifas")
@RestController
@RequestMapping("/api/tarifas/franjas")
@RequiredArgsConstructor
public class TarifaFranjaController {

    private final TarifaFranjaService service;

    /** Los recargos y descuentos por hora o día de una tarifa. */
    @GetMapping("/por-tarifa/{tarifaId}")
    public ApiResponse<List<TarifaFranjaDTO>> byTarifa(@PathVariable Long tarifaId) {
        return ApiResponse.ok(service.findByTarifa(tarifaId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TarifaFranjaDTO> create(@RequestBody TarifaFranjaDTO dto) {
        return ApiResponse.ok(service.save(dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok(null);
    }
}
