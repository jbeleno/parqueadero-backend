package com.usco.parqueaderos_api.report.universal;

import com.usco.parqueaderos_api.audit.service.AuditService;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.util.Buscar;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.report.universal.ConsultaReporte.Resultado;
import com.usco.parqueaderos_api.report.universal.ReporteSpec.Filtros;
import com.usco.parqueaderos_api.report.universal.catalogo.CatalogoReportes;
import com.usco.parqueaderos_api.report.universal.export.CsvExporter;
import com.usco.parqueaderos_api.report.universal.export.PdfExporter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Saca un listado en JSON, CSV o PDF, acotado a lo que quien lo pide puede ver, y lo anota en la auditoría. */
@Service
@RequiredArgsConstructor
public class ReporteUniversalService {

    /** Id que no existe: el filtro devuelve vacío en vez de desactivarse. */
    private static final Long SIN_ACCESO = -1L;
    private static final DateTimeFormatter EN_EL_NOMBRE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HHmmss");

    private final CatalogoReportes catalogo;
    private final ConsultaReporte consulta;
    private final CsvExporter csvExporter;
    private final PdfExporter pdfExporter;
    private final ControlAcceso acceso;
    private final ParqueaderoRepository parqueaderos;
    private final AuditService auditService;

    public enum Formato { CSV, PDF }

    public record Archivo(byte[] bytes, String contentType, String filename, int filas, boolean hayMas) {}

    public List<Map<String, String>> catalogo() {
        return catalogo.disponibles().stream()
                .map(r -> Map.of("clave", r.clave(), "titulo", r.titulo()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Resultado filas(String clave, Filtros pedidos) {
        ReporteSpec reporte = catalogo.exigir(clave);
        Filtros filtros = acotar(pedidos);
        Resultado resultado = consulta.ejecutar(reporte, filtros);
        auditService.log("reporte", null, "EXPORT_JSON", null,
                Map.of("clave", clave, "filas", resultado.filas().size()), filtros.empresaId(), null);
        return resultado;
    }

    @Transactional(readOnly = true)
    public Archivo exportar(String clave, Filtros pedidos, Formato formato) {
        ReporteSpec reporte = catalogo.exigir(clave);
        Filtros filtros = acotar(pedidos);
        Resultado resultado = consulta.ejecutar(reporte, filtros);

        Map<String, Object> detalle = new HashMap<>();
        detalle.put("clave", clave);
        detalle.put("formato", formato.name());
        detalle.put("filas", resultado.filas().size());
        detalle.put("filtros", filtros);
        auditService.log("reporte", null, "EXPORT", null, detalle, filtros.empresaId(),
                "Generacion de reporte " + clave + " formato=" + formato);

        String nombre = "reporte-" + clave + "-" + LocalDateTime.now().format(EN_EL_NOMBRE);
        return switch (formato) {
            case CSV -> new Archivo(csvExporter.exportar(reporte, resultado.filas()), "text/csv", nombre + ".csv",
                    resultado.filas().size(), resultado.hayMas());
            case PDF -> new Archivo(pdfExporter.exportar(reporte, resultado, filtros, acceso.cuenta().correo()),
                    "application/pdf", nombre + ".pdf", resultado.filas().size(), resultado.hayMas());
        };
    }

    /** El ADMIN queda en su empresa y el personal en uno de sus parqueaderos, pida lo que pida. */
    private Filtros acotar(Filtros f) {
        return switch (acceso.alcance()) {
            case TODO -> f;
            case EMPRESA -> con(f, f.parqueaderoId(), acceso.miEmpresaId(), f.usuarioFiltro());
            case PARQUEADEROS -> {
                if (f.parqueaderoId() != null) acceso.exigirAsignadoSiEsPersonal(f.parqueaderoId());
                Long id = f.parqueaderoId() != null ? f.parqueaderoId()
                        : acceso.misParqueaderos().stream().findFirst().orElse(null);
                if (id == null) yield con(f, SIN_ACCESO, SIN_ACCESO, SIN_ACCESO);
                Parqueadero parqueadero = Buscar.porId(parqueaderos, "Parqueadero", id);
                yield con(f, id, parqueadero.getEmpresa().getId(), acceso.miUsuarioId());
            }
            case PROPIO -> con(f, SIN_ACCESO, SIN_ACCESO, SIN_ACCESO);
        };
    }

    private static Filtros con(Filtros f, Long parqueaderoId, Long empresaId, Long usuarioId) {
        return new Filtros(parqueaderoId, empresaId == null ? SIN_ACCESO : empresaId,
                f.desde(), f.hasta(), f.limite(), usuarioId);
    }
}
