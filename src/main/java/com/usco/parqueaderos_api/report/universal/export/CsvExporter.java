package com.usco.parqueaderos_api.report.universal.export;

import com.usco.parqueaderos_api.report.universal.ReporteSpec;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** CSV en UTF-8 con BOM, que es como Excel reconoce las tildes. */
@Component
public class CsvExporter {

    private static final String BOM = "\uFEFF";
    private static final String INICIO_DE_FORMULA = "=+-@\t\r";

    public byte[] exportar(ReporteSpec reporte, List<Map<String, Object>> filas) {
        StringBuilder csv = new StringBuilder(BOM);
        linea(csv, reporte.columnas().values().stream());
        for (Map<String, Object> fila : filas) {
            linea(csv, reporte.columnas().keySet().stream().map(columna -> texto(fila.get(columna))));
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void linea(StringBuilder csv, Stream<String> celdas) {
        csv.append(celdas.map(CsvExporter::entreComillas).collect(Collectors.joining(","))).append('\n');
    }

    /** Un texto escrito por una persona no puede llegar a la hoja de cálculo como fórmula. */
    private static String texto(Object valor) {
        if (valor == null) return "";
        String texto = valor.toString();
        boolean esFormula = valor instanceof String && !texto.isEmpty() && INICIO_DE_FORMULA.indexOf(texto.charAt(0)) >= 0;
        return esFormula ? "'" + texto : texto;
    }

    private static String entreComillas(String texto) {
        boolean hacenFalta = texto.chars().anyMatch(c -> c == ',' || c == '"' || c == '\n' || c == '\r');
        return hacenFalta ? '"' + texto.replace("\"", "\"\"") + '"' : texto;
    }
}
