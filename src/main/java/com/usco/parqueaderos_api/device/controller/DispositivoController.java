package com.usco.parqueaderos_api.device.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.device.dto.DispositivoDTO;
import com.usco.parqueaderos_api.device.service.DispositivoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Dispositivos")
@RestController
@RequestMapping("/api/dispositivos")
@RequiredArgsConstructor
public class DispositivoController {

    private final DispositivoService dispositivoService;

    @GetMapping
    public ApiResponse<List<DispositivoDTO>> getAll() {
        return ApiResponse.ok(dispositivoService.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<DispositivoDTO> getById(@PathVariable Long id) {
        return ApiResponse.ok(dispositivoService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DispositivoDTO> create(@Valid @RequestBody DispositivoDTO dto) {
        return ApiResponse.ok(dispositivoService.save(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<DispositivoDTO> update(@PathVariable Long id, @Valid @RequestBody DispositivoDTO dto) {
        return ApiResponse.ok(dispositivoService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        dispositivoService.delete(id);
    }
}
