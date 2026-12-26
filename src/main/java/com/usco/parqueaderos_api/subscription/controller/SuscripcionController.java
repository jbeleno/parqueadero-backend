package com.usco.parqueaderos_api.subscription.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.subscription.dto.CrearSuscripcionRequest;
import com.usco.parqueaderos_api.subscription.dto.SuscripcionDTO;
import com.usco.parqueaderos_api.subscription.entity.Suscripcion;
import com.usco.parqueaderos_api.subscription.service.SuscripcionMapper;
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
    private final SuscripcionMapper mapper;

    /** El cajero no puede: es un cobro con vigencia. */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ResponseEntity<ApiResponse<SuscripcionDTO>> crear(
            @Valid @RequestBody CrearSuscripcionRequest req) {
        Suscripcion s = suscripcionService.crear(
                req.getVehiculoId(), req.getParqueaderoId(), req.getTarifaId(),
                req.getTipo(), req.getMontoPagado(),
                req.getPuntoParqueoReservadoId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(mapper.completa(s), "Suscripcion creada"));
    }

    /** Lectura: todos los roles operativos pueden ver suscripciones de su scope. */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    public ResponseEntity<ApiResponse<SuscripcionDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(mapper.completa(suscripcionService.findById(id))));
    }

    @GetMapping("/vehiculo/{vehiculoId}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    public ResponseEntity<ApiResponse<List<SuscripcionDTO>>> byVehiculo(
            @PathVariable Long vehiculoId) {
        List<SuscripcionDTO> list = suscripcionService.findByVehiculo(vehiculoId)
                .stream().map(mapper::completa).toList();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @GetMapping("/parqueadero/{parqueaderoId}/activas")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    public ResponseEntity<ApiResponse<List<SuscripcionDTO>>> activasPorParq(
            @PathVariable Long parqueaderoId) {
        List<SuscripcionDTO> list = suscripcionService.findActivasPorParqueadero(parqueaderoId)
                .stream().map(mapper::completa).toList();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    /** Cancelar suscripcion: misma severidad que crear. NO incluye OPERARIO_CAJA. */
    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ResponseEntity<ApiResponse<SuscripcionDTO>> cancelar(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean reembolsar) {
        Suscripcion s = suscripcionService.cancelar(id, reembolsar);
        return ResponseEntity.ok(ApiResponse.ok(mapper.completa(s), "Suscripcion cancelada"));
    }
}
