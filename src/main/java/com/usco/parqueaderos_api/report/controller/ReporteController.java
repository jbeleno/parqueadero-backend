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
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Reportes")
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
    public ApiResponse<ResumenFacturacionDTO> facturacion(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "dia") String agruparPor) {
        return ApiResponse.ok(facturacionService.facturacion(parqueaderoId, desde, hasta, agruparPor));
    }

    /** Facturacion segmentada por tipo de vehiculo. */
    @GetMapping("/facturacion/por-tipo-vehiculo")
    public ApiResponse<List<BucketFacturacionDTO>> porTipoVehiculo(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ApiResponse.ok(facturacionService.porTipoVehiculo(parqueaderoId, desde, hasta));
    }

    /** Facturacion segregada por fuente: TICKET_NORMAL vs SUSCRIPCION. */
    @GetMapping("/facturacion/por-fuente")
    public ApiResponse<List<BucketFacturacionDTO>> porFuente(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ApiResponse.ok(facturacionService.porFuente(parqueaderoId, desde, hasta));
    }

    /** Los vehículos que más vienen y cuánto han pagado. */
    @GetMapping("/top-vehiculos")
    public ApiResponse<List<TopVehiculoDTO>> topVehiculos(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.ok(facturacionService.topVehiculos(parqueaderoId, desde, hasta, limit));
    }

    /** El mes en curso frente al anterior. */
    @GetMapping("/comparativa")
    public ApiResponse<ComparativaPeriodoDTO> comparativa(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaReferencia) {
        return ApiResponse.ok(facturacionService.comparativaMensual(parqueaderoId, fechaReferencia));
    }

    /** Resumen de suscripciones por parqueadero. */
    @GetMapping("/suscripciones/resumen")
    public ApiResponse<ResumenSuscripcionesDTO> resumenSuscripciones(@RequestParam Long parqueaderoId) {
        return ApiResponse.ok(suscripcionesService.resumen(parqueaderoId));
    }

    /** Percentiles de duracion de estadia. */
    @GetMapping("/operacion/duracion")
    public ApiResponse<DuracionEstadiaDTO> duracion(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ApiResponse.ok(operacionService.duracionEstadia(parqueaderoId, desde, hasta));
    }

    /** Tickets agrupados por hora del dia para detectar picos. */
    @GetMapping("/operacion/ocupacion-horaria")
    public ApiResponse<List<OcupacionHoraDTO>> ocupacionHoraria(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ApiResponse.ok(operacionService.ocupacionHoraria(parqueaderoId, fecha));
    }

    /** El cierre de un día. 404 si ese día no se ha cerrado. */
    @GetMapping("/cierre-dia")
    public ApiResponse<CierreDiaDTO> cierreDia(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ApiResponse.ok(cierreDiaService.obtener(parqueaderoId, fecha));
    }

    /** Cierra un día a mano. Si ya estaba cerrado devuelve ese cierre; con forzar=true lo vuelve a calcular. */
    @PostMapping("/cierre-dia/generar")
    public ApiResponse<CierreDiaDTO> generarCierre(
            @RequestParam Long parqueaderoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(defaultValue = "false") boolean forzar) {
        return ApiResponse.ok(cierreDiaService.generarCierre(parqueaderoId, fecha, forzar));
    }
}
