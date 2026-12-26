package com.usco.parqueaderos_api.tariff.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.tariff.dto.TarifaDTO;
import com.usco.parqueaderos_api.tariff.service.TarifaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Tarifas")
@RestController
@RequestMapping("/api/tarifas")
@RequiredArgsConstructor
public class TarifaController {

    private final TarifaService tarifaService;

    @GetMapping
    public ApiResponse<List<TarifaDTO>> getAll(@RequestParam(defaultValue = "false") boolean incluirArchivadas) {
        return ApiResponse.ok(tarifaService.findAll(incluirArchivadas));
    }

    @GetMapping("/{id}")
    public ApiResponse<TarifaDTO> getById(@PathVariable Long id) {
        return ApiResponse.ok(tarifaService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TarifaDTO> create(@Valid @RequestBody TarifaDTO dto) {
        return ApiResponse.ok(tarifaService.save(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<TarifaDTO> update(@PathVariable Long id, @Valid @RequestBody TarifaDTO dto) {
        return ApiResponse.ok(tarifaService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        tarifaService.delete(id);
    }

    /** Retira una tarifa, con su motivo. Los tickets que ya entraron con ella se cobran igual. */
    @PatchMapping("/{id}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<TarifaDTO> archivar(@PathVariable Long id, @RequestParam String motivo) {
        return ApiResponse.ok(tarifaService.archivar(id, motivo));
    }

    @PatchMapping("/{id}/desarchivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<TarifaDTO> desarchivar(@PathVariable Long id) {
        return ApiResponse.ok(tarifaService.desarchivar(id));
    }
}
