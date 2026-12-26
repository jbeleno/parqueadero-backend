package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Los listados que se descargan. */
class ExportarTest extends ApiTestBase {

    @Test
    void cadaListadoDelCatalogoSaleEnLosTresFormatos() throws Exception {
        ticketDeHaceDosHoras(vehiculo(null));
        List<String> claves = new ArrayList<>();
        get("/api/reportes/listado/catalogo", root).data().forEach(reporte -> claves.add(reporte.path("clave").asString()));
        assertThat(claves).hasSizeGreaterThan(5);

        for (String clave : claves) {
            String ruta = "/api/reportes/listado/" + clave + "?empresaId=" + a.empresa();
            assertThat(get(ruta, root).status()).as(clave).isEqualTo(200);
            assertThat(descargar(ruta + "&formato=csv").getContentType()).as(clave).startsWith("text/csv");
            byte[] pdf = descargar(ruta + "&formato=pdf").getContentAsByteArray();
            assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).as(clave).isEqualTo("%PDF-");
        }
        assertThat(get("/api/reportes/listado/tickets?formato=xls", root).error()).isEqualTo("ERR_FORMATO_INVALIDO");
    }

    @Test
    void loQueEscribeUnaPersonaNoLlegaAExcelComoFormula() throws Exception {
        crear("/api/convenios", root, Map.of("parqueaderoId", a.parqueadero(), "nombreComercio", "=1+1, \"SA\"",
                "tipoDescuento", "MONTO_FIJO", "valorDescuento", 1000));

        MockHttpServletResponse csv = descargar("/api/reportes/listado/convenios?formato=csv&empresaId=" + a.empresa());
        assertThat(csv.getContentAsString(StandardCharsets.UTF_8)).startsWith("\uFEFF").contains("\"'=1+1, \"\"SA\"\"\"");
        assertThat(csv.getHeader("X-Reporte-Filas")).isEqualTo("1");
        assertThat(csv.getHeader("Content-Disposition")).contains("reporte-convenios-").endsWith(".csv\"");
    }

    @Test
    void elPdfDiceQuienLoSacoYCuantasFilasTrae() throws Exception {
        ticketDeHaceDosHoras(vehiculo(null));
        PdfReader pdf = new PdfReader(descargar("/api/reportes/listado/tickets?formato=pdf&empresaId=" + a.empresa())
                .getContentAsByteArray());
        assertThat(new PdfTextExtractor(pdf).getTextFromPage(1)).contains(root.correo(), "Total de filas: 1");
    }

    private MockHttpServletResponse descargar(String ruta) throws Exception {
        MockHttpServletResponse respuesta = mvc.perform(MockMvcRequestBuilders.get(ruta)
                .header("Authorization", "Bearer " + root.token())).andReturn().getResponse();
        assertThat(respuesta.getStatus()).as(ruta).isEqualTo(200);
        return respuesta;
    }
}
