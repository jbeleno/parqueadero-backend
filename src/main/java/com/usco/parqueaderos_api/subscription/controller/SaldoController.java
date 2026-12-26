package com.usco.parqueaderos_api.subscription.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.subscription.dto.AbonarSaldoRequest;
import com.usco.parqueaderos_api.subscription.dto.MovimientoSaldoDTO;
import com.usco.parqueaderos_api.subscription.dto.SuscripcionDTO;
import com.usco.parqueaderos_api.subscription.entity.Suscripcion;
import com.usco.parqueaderos_api.subscription.service.SaldoService;
import com.usco.parqueaderos_api.subscription.service.SuscripcionMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/saldos")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class SaldoController {

    private final SaldoService saldoService;
    private final SuscripcionMapper mapper;

    @PostMapping("/abonar")
    public ResponseEntity<ApiResponse<SuscripcionDTO>> abonar(@Valid @RequestBody AbonarSaldoRequest req) {
        Suscripcion abono = saldoService.abonar(
                req.getVehiculoId(), req.getParqueaderoId(), req.getTarifaId(), req.getMonto());
        return ResponseEntity.ok(ApiResponse.ok(mapper.resumen(abono), "Saldo abonado"));
    }

    @GetMapping("/suscripcion/{id}/movimientos")
    public ResponseEntity<ApiResponse<List<MovimientoSaldoDTO>>> historial(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                saldoService.historial(id).stream().map(mapper::movimiento).toList()));
    }

    /** Corrección manual, con motivo. */
    @PostMapping("/suscripcion/{id}/ajustar")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<MovimientoSaldoDTO>> ajustar(
            @PathVariable Long id, @Valid @RequestBody AjusteSaldoRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(
                mapper.movimiento(saldoService.ajustar(id, req.getMonto(), req.getMotivo())), "Ajuste registrado"));
    }

    @Data
    public static class AjusteSaldoRequest {
        @NotNull(message = "monto es obligatorio")
        private Double monto;
        private String motivo;
    }
}
