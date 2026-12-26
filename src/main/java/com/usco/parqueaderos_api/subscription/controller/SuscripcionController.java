package com.usco.parqueaderos_api.subscription.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.subscription.dto.CrearSuscripcionRequest;
import com.usco.parqueaderos_api.subscription.dto.SuscripcionDTO;
import com.usco.parqueaderos_api.subscription.service.SuscripcionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/suscripciones")
@RequiredArgsConstructor
public class SuscripcionController {

    private final SuscripcionService suscripcionService;

    /** El cajero no puede: es un cobro con vigencia. */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ResponseEntity<ApiResponse<SuscripcionDTO>> crear(
            @Valid @RequestBody CrearSuscripcionRequest req) {
        SuscripcionDTO creada = suscripcionService.crear(
                req.getVehiculoId(), req.getParqueaderoId(), req.getTarifaId(),
                req.getTipo(), req.getMontoPagado(),
                req.getPuntoParqueoReservadoId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(creada, "Suscripcion creada"));
    }

    /** Lectura: todos los roles operativos pueden ver suscripciones de su scope. */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    public ResponseEntity<ApiResponse<SuscripcionDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(suscripcionService.findById(id)));
    }

    @GetMapping("/vehiculo/{vehiculoId}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    public ResponseEntity<ApiResponse<List<SuscripcionDTO>>> byVehiculo(
            @PathVariable Long vehiculoId) {
        return ResponseEntity.ok(ApiResponse.ok(suscripcionService.findByVehiculo(vehiculoId)));
    }

    @GetMapping("/parqueadero/{parqueaderoId}/activas")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    public ResponseEntity<ApiResponse<List<SuscripcionDTO>>> activasPorParq(
            @PathVariable Long parqueaderoId) {
        return ResponseEntity.ok(ApiResponse.ok(suscripcionService.findActivasPorParqueadero(parqueaderoId)));
    }

    /** Cancelar suscripcion: misma severidad que crear. NO incluye OPERARIO_CAJA. */
    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ResponseEntity<ApiResponse<SuscripcionDTO>> cancelar(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean reembolsar) {
        return ResponseEntity.ok(ApiResponse.ok(suscripcionService.cancelar(id, reembolsar), "Suscripcion cancelada"));
    }
}
