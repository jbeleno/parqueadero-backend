package com.usco.parqueaderos_api.subscription.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.subscription.dto.CrearSuscripcionRequest;
import com.usco.parqueaderos_api.subscription.dto.SuscripcionDTO;
import com.usco.parqueaderos_api.subscription.service.SuscripcionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Suscripciones y saldos")
@RestController
@RequestMapping("/api/suscripciones")
@RequiredArgsConstructor
public class SuscripcionController {

    private final SuscripcionService suscripcionService;

    /** Vende una mensualidad, un pase de día o un abono. El operario de caja no puede. */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SuscripcionDTO> crear(@Valid @RequestBody CrearSuscripcionRequest req) {
        SuscripcionDTO creada = suscripcionService.crear(
                req.getVehiculoId(), req.getParqueaderoId(), req.getTarifaId(),
                req.getTipo(), req.getMontoPagado(),
                req.getPuntoParqueoReservadoId());
        return ApiResponse.ok(creada, "Suscripcion creada");
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    public ApiResponse<SuscripcionDTO> getById(@PathVariable Long id) {
        return ApiResponse.ok(suscripcionService.findById(id));
    }

    /** Las suscripciones de un vehículo en los parqueaderos que alcanza quien pregunta. */
    @GetMapping("/vehiculo/{vehiculoId}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    public ApiResponse<List<SuscripcionDTO>> byVehiculo(@PathVariable Long vehiculoId) {
        return ApiResponse.ok(suscripcionService.findByVehiculo(vehiculoId));
    }

    /** Las suscripciones activas de un parqueadero. */
    @GetMapping("/parqueadero/{parqueaderoId}/activas")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    public ApiResponse<List<SuscripcionDTO>> activasPorParq(@PathVariable Long parqueaderoId) {
        return ApiResponse.ok(suscripcionService.findActivasPorParqueadero(parqueaderoId));
    }

    /** Cancela una suscripción y libera su punto reservado. El operario de caja no puede. */
    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<SuscripcionDTO> cancelar(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean reembolsar) {
        return ApiResponse.ok(suscripcionService.cancelar(id, reembolsar), "Suscripcion cancelada");
    }
}
