package com.usco.parqueaderos_api.vehicle.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.common.dto.Pagina;
import com.usco.parqueaderos_api.vehicle.dto.VehiculoDTO;
import com.usco.parqueaderos_api.vehicle.service.VehiculoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Vehículos")
@RestController
@RequestMapping("/api/vehiculos")
@RequiredArgsConstructor
public class VehiculoController {

    private final VehiculoService vehiculoService;

    /** Los vehículos que ve quien pregunta. Con soloMiEmpresa=true, un ADMIN ve solo los que han pasado por sus parqueaderos. */
    @GetMapping
    public ResponseEntity<ApiResponse<List<VehiculoDTO>>> getAll(
            @ParameterObject Pagina pagina,
            @RequestParam(name = "soloMiEmpresa", required = false, defaultValue = "false") boolean soloMiEmpresa,
            @RequestParam(name = "incluirArchivados", required = false, defaultValue = "false") boolean incluirArchivados) {
        return Pagina.respuesta(vehiculoService.findAll(soloMiEmpresa, incluirArchivados, pagina.porId()));
    }

    /** Retira un vehículo que no está dentro de ningún parqueadero. */
    @PatchMapping("/{id}/archivar")
    public ApiResponse<VehiculoDTO> archivar(@PathVariable Long id) {
        return ApiResponse.ok(vehiculoService.archivar(id));
    }

    @PatchMapping("/{id}/desarchivar")
    public ApiResponse<VehiculoDTO> desarchivar(@PathVariable Long id) {
        return ApiResponse.ok(vehiculoService.desarchivar(id));
    }

    @GetMapping("/{id}")
    public ApiResponse<VehiculoDTO> getById(@PathVariable Long id) {
        return ApiResponse.ok(vehiculoService.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<VehiculoDTO> create(@Valid @RequestBody VehiculoDTO dto) {
        return ApiResponse.ok(vehiculoService.save(dto));
    }

    @PutMapping("/{id}")
    public ApiResponse<VehiculoDTO> update(@PathVariable Long id, @Valid @RequestBody VehiculoDTO dto) {
        return ApiResponse.ok(vehiculoService.update(id, dto));
    }

    /** Borra un vehículo sin historial. Con historial, 409: se archiva. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        vehiculoService.delete(id);
    }
}
