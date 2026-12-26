package com.usco.parqueaderos_api.parking.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.parking.dto.ConfiguracionReciboDTO;
import com.usco.parqueaderos_api.parking.service.ConfiguracionReciboService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Parqueaderos")
@RestController
@RequestMapping("/api/parqueaderos")
@RequiredArgsConstructor
public class ConfiguracionReciboController {

    private final ConfiguracionReciboService service;

    /** Los textos que el parqueadero pone en sus recibos. */
    @GetMapping("/{id}/configuracion-recibo")
    public ApiResponse<ConfiguracionReciboDTO> obtener(@PathVariable Long id) {
        return ApiResponse.ok(service.obtener(id));
    }

    /** Cambia los textos de los recibos. Lo que no viene se queda como estaba. */
    @PatchMapping("/{id}/configuracion-recibo")
    @PreAuthorize("hasAnyRole('ADMIN','ADMIN_PARQUEADERO','SUPER_ADMIN')")
    public ApiResponse<ConfiguracionReciboDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ConfiguracionReciboDTO dto) {
        return ApiResponse.ok(service.actualizar(id, dto));
    }
}
