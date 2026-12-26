package com.usco.parqueaderos_api.report.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.report.dto.BucketFacturacionDTO;
import com.usco.parqueaderos_api.report.dto.CierreDiaDTO;
import com.usco.parqueaderos_api.report.dto.ComparativaPeriodoDTO;
import com.usco.parqueaderos_api.report.dto.DuracionEstadiaDTO;
import com.usco.parqueaderos_api.report.dto.OcupacionHoraDTO;
import com.usco.parqueaderos_api.report.dto.ResumenFacturacionDTO;
import com.usco.parqueaderos_api.report.dto.ResumenSuscripcionesDTO;
import com.usco.parqueaderos_api.report.dto.TopVehiculoDTO;
import com.usco.parqueaderos_api.report.service.CierreDiaService;
import com.usco.parqueaderos_api.report.service.ReporteFacturacionService;
import com.usco.parqueaderos_api.report.service.ReporteOperacionService;
import com.usco.parqueaderos_api.report.service.ReporteSuscripcionesService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Endpoints de reporting / dashboard. Requieren ADMIN o SUPER_ADMIN.
 */
@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class ReporteController {

    private final ReporteFacturacionService facturacionService;
    private final ReporteSuscripcionesService suscripcionesService;
    private final ReporteOperacionService operacionService;
    private final CierreDiaService cierreDiaService;

    /** Facturacion en un rango, agrupada por dia/semana/mes. */
    @GetMapping("/facturacion")
    public ResponseEntity<ApiResponse<ResumenFacturacionDTO>> facturacion(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "dia") String agruparPor) {
        return ResponseEntity.ok(ApiResponse.ok(
                facturacionService.facturacion(parqueaderoId, desde, hasta, agruparPor)));
    }

    /** Facturacion segmentada por tipo de vehiculo. */
    @GetMapping("/facturacion/por-tipo-vehiculo")
    public ResponseEntity<ApiResponse<List<BucketFacturacionDTO>>> porTipoVehiculo(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(ApiResponse.ok(
                facturacionService.porTipoVehiculo(parqueaderoId, desde, hasta)));
    }

    /** Facturacion segregada por fuente: TICKET_NORMAL vs SUSCRIPCION. */
    @GetMapping("/facturacion/por-fuente")
    public ResponseEntity<ApiResponse<List<BucketFacturacionDTO>>> porFuente(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(ApiResponse.ok(
                facturacionService.porFuente(parqueaderoId, desde, hasta)));
    }

    /** Top vehiculos por visitas / facturacion. */
    @GetMapping("/top-vehiculos")
    public ResponseEntity<ApiResponse<List<TopVehiculoDTO>>> topVehiculos(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.ok(
                facturacionService.topVehiculos(parqueaderoId, desde, hasta, limit)));
    }

    /** Comparativa mes actual vs mes anterior. */
    @GetMapping("/comparativa")
    public ResponseEntity<ApiResponse<ComparativaPeriodoDTO>> comparativa(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaReferencia) {
        return ResponseEntity.ok(ApiResponse.ok(
                facturacionService.comparativaMensual(parqueaderoId, fechaReferencia)));
    }

    /** Resumen de suscripciones por parqueadero. */
    @GetMapping("/suscripciones/resumen")
    public ResponseEntity<ApiResponse<ResumenSuscripcionesDTO>> resumenSuscripciones(
            @RequestParam Long parqueaderoId) {
        return ResponseEntity.ok(ApiResponse.ok(
                suscripcionesService.resumen(parqueaderoId)));
    }

    /** Percentiles de duracion de estadia. */
    @GetMapping("/operacion/duracion")
    public ResponseEntity<ApiResponse<DuracionEstadiaDTO>> duracion(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(ApiResponse.ok(
                operacionService.duracionEstadia(parqueaderoId, desde, hasta)));
    }

    /** Tickets agrupados por hora del dia para detectar picos. */
    @GetMapping("/operacion/ocupacion-horaria")
    public ResponseEntity<ApiResponse<List<OcupacionHoraDTO>>> ocupacionHoraria(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(ApiResponse.ok(
                operacionService.ocupacionHoraria(parqueaderoId, fecha)));
    }

    /** Cierre de caja diario (existente). Si no hay, devuelve 404. */
    @GetMapping("/cierre-dia")
    public ResponseEntity<ApiResponse<CierreDiaDTO>> cierreDia(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(ApiResponse.ok(cierreDiaService.obtener(parqueaderoId, fecha)));
    }

    /**
     * Genera cierre del dia manualmente.
     * - Por defecto idempotente: si ya existe no lo recrea.
     * - Si forzar=true (SUPER_ADMIN tipico), borra el cierre existente y lo
     *   recalcula. Util tras un backfill de facturas que cambia los totales.
     */
    @PostMapping("/cierre-dia/generar")
    public ResponseEntity<ApiResponse<CierreDiaDTO>> generarCierre(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(defaultValue = "false") boolean forzar) {
        return ResponseEntity.ok(ApiResponse.ok(
                cierreDiaService.generarCierre(parqueaderoId, fecha, forzar)));
    }
}
