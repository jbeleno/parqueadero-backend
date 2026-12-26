package com.usco.parqueaderos_api.report.universal;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.report.universal.ConsultaReporte.Resultado;
import com.usco.parqueaderos_api.report.universal.ReporteUniversalService.Formato;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Los listados exportables: {@code GET /api/reportes/listado/{recurso}?formato=json|csv|pdf}. */
@Tag(name = "Reportes")
@RestController
@RequestMapping("/api/reportes/listado")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
public class ReporteUniversalController {

    /** Dice si el reporte se cortó en el límite de filas. */
    private static final String HAY_MAS = "X-Reporte-Hay-Mas";

    private final ReporteUniversalService service;

    /** Qué listados se pueden exportar. */
    @GetMapping("/catalogo")
    public ApiResponse<List<Map<String, String>>> catalogo() {
        return ApiResponse.ok(service.catalogo());
    }

    /** Un listado en JSON, CSV o PDF, de 5000 filas como mucho. Si hay más, la cabecera {@code X-Reporte-Hay-Mas} es {@code true}. */
    @GetMapping("/{recurso}")
    public ResponseEntity<?> generar(
            @PathVariable String recurso,
            @RequestParam(defaultValue = "json") String formato,
            @RequestParam(required = false) Long parqueaderoId,
            @RequestParam(required = false) Long empresaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Integer limite,
            @RequestParam(required = false) Long usuarioFiltro
    ) {
        ReporteSpec.Filtros filtros = new ReporteSpec.Filtros(
                parqueaderoId, empresaId, desde, hasta, limite, usuarioFiltro);
        if ("json".equalsIgnoreCase(formato)) {
            Resultado resultado = service.filas(recurso, filtros);
            return ResponseEntity.ok().header(HAY_MAS, String.valueOf(resultado.hayMas())).body(ApiResponse.ok(resultado.filas()));
        }
        Optional<Formato> archivo = Arrays.stream(Formato.values())
                .filter(f -> f.name().equalsIgnoreCase(formato)).findFirst();
        if (archivo.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    "formato invalido: " + formato + " (usar json|csv|pdf)", "ERR_FORMATO_INVALIDO"));
        }
        ReporteUniversalService.Archivo res = service.exportar(recurso, filtros, archivo.get());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + res.filename() + "\"")
                .contentType(MediaType.parseMediaType(res.contentType()))
                .header("X-Reporte-Filas", String.valueOf(res.filas()))
                .header(HAY_MAS, String.valueOf(res.hayMas()))
                .body(res.bytes());
    }
}
