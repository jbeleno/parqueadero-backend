package com.usco.parqueaderos_api.report;

import com.usco.parqueaderos_api.report.universal.ReporteSpec;
import com.usco.parqueaderos_api.report.universal.export.CsvExporter;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CsvExporterTest {

    private static final ReporteSpec REPORTE = ReporteSpec.reporte("r", "R", Set.of())
            .columna("nombre", "Nombre", "x").columna("monto", "Monto", "y").orden("x");

    @Test
    void unTextoConFormaDeFormulaLlegaComoTextoYUnNumeroNegativoComoNumero() {
        assertThat(csv(Map.of("nombre", "=HYPERLINK(\"x\")", "monto", -5.5)))
                .isEqualTo("\uFEFFNombre,Monto\n\"'=HYPERLINK(\"\"x\"\")\",-5.5\n");
    }

    @Test
    void laComaVaEntreComillasYElVacioSeQuedaVacio() {
        assertThat(csv(Map.of("nombre", "a,b"))).isEqualTo("\uFEFFNombre,Monto\n\"a,b\",\n");
    }

    private static String csv(Map<String, Object> fila) {
        return new String(new CsvExporter().exportar(REPORTE, List.of(fila)), StandardCharsets.UTF_8);
    }
}
