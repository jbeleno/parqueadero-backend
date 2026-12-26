package com.usco.parqueaderos_api.billing.controller;

import com.usco.parqueaderos_api.billing.dto.DeudaVehiculoDTO;
import com.usco.parqueaderos_api.billing.service.DeudaService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Facturación")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DeudaController {

    private final DeudaService deudaService;

    /** Lo que debe un vehículo: sus facturas pendientes. */
    @GetMapping("/vehiculos/{id}/deuda")
    public ApiResponse<DeudaVehiculoDTO> deudaVehiculo(@PathVariable Long id) {
        return ApiResponse.ok(deudaService.deudaPorVehiculo(id));
    }

    /** Los vehículos con facturas pendientes, primero el que más debe. */
    @GetMapping("/vehiculos/morosos")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<List<DeudaVehiculoDTO>> morosos() {
        return ApiResponse.ok(deudaService.listarMorosos());
    }
}
