package com.usco.parqueaderos_api.report.universal.export;

import com.usco.parqueaderos_api.report.universal.ConsultaReporte.Resultado;
import com.usco.parqueaderos_api.report.universal.ReporteSpec;
import org.openpdf.text.Document;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** El listado en PDF: título, filtros, tabla y total de filas. */
@Component
public class PdfExporter {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Color CABECERA = new Color(50, 60, 90);
    private static final Color RENGLON = new Color(245, 245, 250);
    private static final int MAXIMO_POR_CELDA = 60;

    public byte[] exportar(ReporteSpec spec, Resultado resultado, ReporteSpec.Filtros filtros, String usuarioGen) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Font pequena = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.DARK_GRAY);
        Document pdf = new Document(PageSize.A4.rotate(), 30, 30, 30, 30);
        PdfWriter.getInstance(pdf, salida);
        pdf.open();
        pdf.add(new Paragraph(spec.titulo(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.BLACK)));
        Paragraph procedencia = new Paragraph(procedencia(filtros, usuarioGen), pequena);
        procedencia.setSpacingAfter(8f);
        pdf.add(procedencia);
        pdf.add(tabla(spec.columnas(), resultado.filas()));
        Paragraph total = new Paragraph("Total de filas: " + resultado.filas().size()
                + (resultado.hayMas() ? ". Hay más: acota las fechas para verlas todas" : ""), pequena);
        total.setSpacingBefore(10f);
        pdf.add(total);
        pdf.close();
        return salida.toByteArray();
    }

    private String procedencia(ReporteSpec.Filtros filtros, String usuarioGen) {
        StringBuilder texto = new StringBuilder("Generado: ").append(LocalDateTime.now().format(FMT));
        anadir(texto, "Por", usuarioGen);
        if (filtros != null) {
            anadir(texto, "Empresa", filtros.empresaId());
            anadir(texto, "Parqueadero", filtros.parqueaderoId());
            anadir(texto, "Desde", filtros.desde());
            anadir(texto, "Hasta", filtros.hasta());
        }
        return texto.toString();
    }

    private void anadir(StringBuilder texto, String nombre, Object valor) {
        if (valor != null) texto.append(" | ").append(nombre).append(": ").append(valor);
    }

    private PdfPTable tabla(Map<String, String> columnas, List<Map<String, Object>> filas) {
        PdfPTable tabla = new PdfPTable(columnas.size());
        tabla.setWidthPercentage(100);
        tabla.setHeaderRows(1);
        Font deCabecera = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
        columnas.values().forEach(nombre -> tabla.addCell(celda(nombre, deCabecera, CABECERA, 5f)));
        Font normal = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
        for (int i = 0; i < filas.size(); i++) {
            for (String columna : columnas.keySet()) {
                tabla.addCell(celda(recortado(filas.get(i).get(columna)), normal, i % 2 == 0 ? Color.WHITE : RENGLON, 4f));
            }
        }
        return tabla;
    }

    private PdfPCell celda(String texto, Font letra, Color fondo, float margen) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, letra));
        celda.setBackgroundColor(fondo);
        celda.setPadding(margen);
        return celda;
    }

    private String recortado(Object valor) {
        String texto = valor == null ? "" : valor.toString();
        return texto.length() > MAXIMO_POR_CELDA ? texto.substring(0, MAXIMO_POR_CELDA - 3) + "..." : texto;
    }
}
