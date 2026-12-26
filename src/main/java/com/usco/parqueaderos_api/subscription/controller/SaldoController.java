package com.usco.parqueaderos_api.subscription.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.subscription.dto.AbonarSaldoRequest;
import com.usco.parqueaderos_api.subscription.dto.MovimientoSaldoDTO;
import com.usco.parqueaderos_api.subscription.dto.SuscripcionDTO;
import com.usco.parqueaderos_api.subscription.service.SaldoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Suscripciones y saldos")
@RestController
@RequestMapping("/api/saldos")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class SaldoController {

    private final SaldoService saldoService;

    /** Recarga el abono activo del vehículo o, si no tiene, le abre uno con ese saldo. */
    @PostMapping("/abonar")
    public ApiResponse<SuscripcionDTO> abonar(@Valid @RequestBody AbonarSaldoRequest req) {
        return ApiResponse.ok(saldoService.abonar(
                req.getVehiculoId(), req.getParqueaderoId(), req.getTarifaId(), req.getMonto()), "Saldo abonado");
    }

    /** Cada recarga, consumo, devolución y ajuste de un abono, de lo más nuevo a lo más viejo. */
    @GetMapping("/suscripcion/{id}/movimientos")
    public ApiResponse<List<MovimientoSaldoDTO>> historial(@PathVariable Long id) {
        return ApiResponse.ok(saldoService.historial(id));
    }

    /** Corrige el saldo de un abono, con su motivo. Solo SUPER_ADMIN. */
    @PostMapping("/suscripcion/{id}/ajustar")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<MovimientoSaldoDTO> ajustar(@PathVariable Long id, @Valid @RequestBody AjusteSaldoRequest req) {
        return ApiResponse.ok(saldoService.ajustar(id, req.getMonto(), req.getMotivo()), "Ajuste registrado");
    }

    @Data
    public static class AjusteSaldoRequest {
        @NotNull(message = "monto es obligatorio")
        private Double monto;
        private String motivo;
    }
}
