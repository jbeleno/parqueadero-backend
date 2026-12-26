package com.usco.parqueaderos_api.billing.controller;

import com.usco.parqueaderos_api.billing.service.BackfillFacturaService;
import com.usco.parqueaderos_api.billing.service.BackfillFacturaService.BackfillResult;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "Facturación")
@RestController
@RequestMapping("/api/admin/backfill")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminBackfillController {

    private final BackfillFacturaService backfillService;

    /** Qué tickets cerrados y con monto se quedaron sin factura en esas fechas. No crea nada. */
    @GetMapping("/facturas-faltantes")
    public ApiResponse<BackfillResult> dryRun(
            @RequestParam(required = false) Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ApiResponse.ok(backfillService.ejecutar(parqueaderoId, desde, hasta, true));
    }

    /** Emite las facturas que faltan en esas fechas. Todas llevan el mismo «origen», que empieza por BACKFILL_. */
    @PostMapping("/facturas-faltantes")
    public ApiResponse<BackfillResult> aplicar(
            @RequestParam(required = false) Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ApiResponse.ok(backfillService.ejecutar(parqueaderoId, desde, hasta, false));
    }
}
