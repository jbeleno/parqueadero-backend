package com.usco.parqueaderos_api.flujos;

import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import com.usco.parqueaderos_api.report.service.CierreDiaJob;
import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReportesTest extends ApiTestBase {

    @Autowired private CierreDiaJob cierreDiaJob;

    @Test
    void loAnuladoNoCuentaComoFacturado() throws Exception {
        LocalDate hoy = LocalDate.now();
        facturaDeHoy(3000, "ANULADA");
        facturaDeHoy(2000, "PENDIENTE");
        String rango = "?parqueaderoId=" + b.parqueadero() + "&desde=" + hoy + "&hasta=" + hoy;

        JsonNode resumen = get("/api/reportes/facturacion" + rango, root).data();
        assertThat(resumen.path("totalFacturado").asDouble()).isEqualTo(2000);
        assertThat(resumen.path("totalPendiente").asDouble()).isEqualTo(2000);
        assertThat(resumen.path("cantidadFacturas").asInt()).isEqualTo(1);
        assertThat(resumen.path("cantidadTickets").asInt()).isEqualTo(2);
        assertThat(get("/api/reportes/facturacion/por-fuente" + rango, root).data().path(0).path("facturado").asDouble())
                .isEqualTo(2000);
        JsonNode cierre = llamar("POST", "/api/reportes/cierre-dia/generar?parqueaderoId=" + b.parqueadero()
                + "&fecha=" + hoy, root, null).data();
        assertThat(cierre.path("facturasEmitidas").asInt()).isEqualTo(1);
        assertThat(cierre.path("totalPendiente").asDouble()).isEqualTo(2000);
    }

    @Test
    void laMedianocheSiguienteEsDeOtroDia() throws Exception {
        LocalDate dia = LocalDate.now().minusDays(3);
        long ticket = ticket(b, vehiculo(null));
        jdbc.update("UPDATE ticket SET fecha_hora_entrada = ?, estado = 'ANULADO' WHERE id = ?",
                dia.plusDays(1).atStartOfDay(), ticket);
        String de = "/api/reportes/facturacion?parqueaderoId=" + b.parqueadero() + "&desde=%s&hasta=%s";

        assertThat(get(de.formatted(dia, dia), root).data().path("cantidadTickets").asInt()).isZero();
        assertThat(get(de.formatted(dia.plusDays(1), dia.plusDays(1)), root).data().path("cantidadTickets").asInt()).isEqualTo(1);
    }

    @Test
    void todosLosReportesDeFabricaSeEjecutan() throws Exception {
        Map<String, Object> filtros = Map.of("parqueaderoId", b.parqueadero(),
                "desde", LocalDate.now() + "T00:00:00", "hasta", LocalDate.now().plusDays(1) + "T00:00:00");
        JsonNode reportes = get("/api/reportes-parametrizables", root).data();

        assertThat(reportes.size()).isGreaterThanOrEqualTo(14);
        for (JsonNode reporte : reportes) {
            String clave = reporte.path("clave").asString();
            assertThat(llamar("POST", "/api/reportes-parametrizables/" + clave + "/ejecutar", root, filtros).status())
                    .as(clave).isEqualTo(200);
        }
    }

    @Test
    void elAdminSoloSumaLoDeSuEmpresaAunqueLaPlantillaNoFiltre() throws Exception {
        LocalDate hoy = LocalDate.now();
        facturaDeHoy(5000, "PENDIENTE");
        long factura = jdbc.queryForObject("SELECT MAX(id) FROM factura WHERE parqueadero_id = ?", Long.class, b.parqueadero());
        assertThat(llamar("POST", "/api/pagos", root, Map.of("facturaId", factura, "monto", 5000, "metodo", "NEQUI",
                "fechaHora", hoy.atTime(12, 0).toString(), "estado", "COMPLETADO")).status()).isIn(200, 201);
        Map<String, Object> rango = Map.of("desde", hoy + "T00:00:00", "hasta", hoy.plusDays(1) + "T00:00:00");
        String ruta = "/api/reportes-parametrizables/ingresos_por_metodo/ejecutar";

        assertThat(llamar("POST", ruta, cuenta(a.empresa(), ADMIN), rango).data().path("filas")).isEmpty();
        JsonNode deB = llamar("POST", ruta, cuenta(b.empresa(), ADMIN), rango).data().path("filas");
        assertThat(deB).hasSize(1);
        assertThat(deB.path(0).path("total").asDouble()).isEqualTo(5000);
    }

    @Test
    void lasPlantillasTampocoEnsenanLoDeOtraEmpresaQueNoTienePagos() throws Exception {
        jdbc.update("INSERT INTO resolucion_dian (parqueadero_id, nombre, numero_resolucion, fecha_resolucion, "
                + "rango_inicial, rango_final, consecutivo_actual, vigente_desde, vigente_hasta, principal) "
                + "VALUES (?, 'R', ?, now(), 1, 10, 9, now(), now() + interval '1 year', true)", b.parqueadero(), unico());
        long visitante = vehiculo(null);
        ticket(b, visitante);
        jdbc.update("UPDATE vehiculo SET es_visitante = true, ultima_actividad = now() WHERE id = ?", visitante);
        Cuenta adminA = cuenta(a.empresa(), ADMIN), adminB = cuenta(b.empresa(), ADMIN);
        Map<String, Object> rango = Map.of("desde", LocalDate.now().minusDays(1).toString(), "hasta", LocalDate.now().toString());

        for (String clave : new String[]{"resoluciones_dian_agotandose", "vehiculos_visitantes_activos"}) {
            assertThat(ejecutar(clave, adminA, rango)).as(clave).isEmpty();
            assertThat(ejecutar(clave, adminB, rango)).as(clave).hasSize(1);
        }
        assertThat(ejecutar("rotacion_promedio", adminA, rango)).as("un punto por parqueadero").hasSize(1);
    }

    @Test
    void hastaSinHoraIncluyeEseDia() throws Exception {
        facturaDeHoy(5000, "PENDIENTE");
        crear("/api/pagos", root, Map.of("facturaId", jdbc.queryForObject("SELECT MAX(id) FROM factura WHERE parqueadero_id = ?",
                Long.class, b.parqueadero()), "monto", 5000, "metodo", "NEQUI"));
        String hoy = LocalDate.now().toString();

        assertThat(ejecutar("ingresos_diarios", cuenta(b.empresa(), ADMIN), Map.of("desde", hoy, "hasta", hoy))).hasSize(1);
    }

    @Test
    void unReporteCortadoLoDice() throws Exception {
        ticket(b, vehiculo(null));
        ticket(a, vehiculo(null));

        for (String formato : new String[]{"json", "csv", "pdf"}) {
            for (int limite : new int[]{1, 5000}) {
                assertThat(mvc.perform(MockMvcRequestBuilders.get("/api/reportes/listado/tickets?formato=" + formato + "&limite=" + limite
                                + (limite == 1 ? "" : "&parqueaderoId=" + b.parqueadero()))
                        .header("Authorization", "Bearer " + root.token())).andReturn().getResponse().getHeader("X-Reporte-Hay-Mas"))
                        .as(formato).isEqualTo(String.valueOf(limite == 1));
            }
        }
    }

    @Test
    void elEncargadoSoloExportaSuPropiaAuditoria() throws Exception {
        assertThat(llamar("PUT", "/api/empresas/" + b.empresa(), cuenta(b.empresa(), ADMIN),
                Map.of("nombre", "E " + unico(), "estadoId", 1)).status()).isEqualTo(200);

        assertThat(get("/api/reportes/listado/audit-log", cuenta(b.empresa(), ADMIN)).data().size()).isPositive();
        assertThat(get("/api/reportes/listado/audit-log", personal(b, ADMIN_PARQUEADERO)).data().size()).isZero();
    }

    private JsonNode ejecutar(String clave, Cuenta quien, Map<String, Object> filtros) throws Exception {
        Respuesta r = llamar("POST", "/api/reportes-parametrizables/" + clave + "/ejecutar", quien, filtros);
        assertThat(r.status()).as("%s -> %s", clave, r.body()).isEqualTo(200);
        return r.data().path("filas");
    }

    @Test
    void unReporteQueFallaQuedaEnElHistorial() throws Exception {
        Cuenta admin = cuenta(b.empresa(), ADMIN);

        assertThat(llamar("POST", "/api/reportes-parametrizables/ingresos_por_metodo/ejecutar", admin, Map.of()).status())
                .isEqualTo(422);

        JsonNode historial = get("/api/reportes-historial", admin).data();
        assertThat(historial).hasSize(1);
        assertThat(historial.path(0).path("estado").asString()).isEqualTo("ERROR");
    }

    @Test
    void elAdminSoloExportaLosVehiculosQuePasaronPorSuEmpresa() throws Exception {
        long deB = vehiculo(null);
        ticket(b, deB);

        assertThat(get("/api/reportes/listado/vehiculos", cuenta(a.empresa(), ADMIN)).ids()).doesNotContain(deB);
        assertThat(get("/api/reportes/listado/vehiculos", cuenta(b.empresa(), ADMIN)).ids()).containsExactly(deB);
    }

    @Test
    void elJobCierraUnaSolaVezYSoloLoQueSigueEnUso() {
        jdbc.update("UPDATE parqueadero SET estado_id = 3 WHERE id = ?", a.parqueadero());

        cierreDiaJob.cerrarElDia();
        cierreDiaJob.cerrarElDia();

        assertThat(cierres(b.parqueadero())).isEqualTo(1);
        assertThat(cierres(a.parqueadero())).isZero();
    }

    @Test
    void elJobRehaceElCierreQueAlguienSacoAntesDeTerminarElDia() throws Exception {
        String ayer = LocalDate.now().minusDays(1).toString();
        crear("/api/reportes/cierre-dia/generar?parqueaderoId=" + b.parqueadero() + "&fecha=" + ayer, root, null);
        jdbc.update("UPDATE cierre_dia SET tickets_cerrados = 77 WHERE parqueadero_id = ?", b.parqueadero());

        cierreDiaJob.cerrarElDia();
        assertThat(cerrados()).as("se sacó con el día terminado").isEqualTo(77);

        jdbc.update("UPDATE cierre_dia SET generado_en = fecha + time '18:00' WHERE parqueadero_id = ?", b.parqueadero());
        cierreDiaJob.cerrarElDia();
        assertThat(cerrados()).isZero();
        assertThat(cierres(b.parqueadero())).isEqualTo(1);
    }

    private int cerrados() {
        return jdbc.queryForObject("SELECT tickets_cerrados FROM cierre_dia WHERE parqueadero_id = ?", Integer.class,
                b.parqueadero());
    }

    private int cierres(long parqueadero) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM cierre_dia WHERE parqueadero_id = ?", Integer.class, parqueadero);
    }

    private void facturaDeHoy(int valor, String estado) throws Exception {
        long vehiculo = vehiculo(null);
        long ticket = ticket(b, vehiculo);
        jdbc.update("UPDATE ticket SET fecha_hora_entrada = ?, estado = 'CERRADO', fecha_hora_salida = ? WHERE id = ?",
                LocalDate.now().atStartOfDay(), LocalDate.now().atStartOfDay().plusSeconds(1), ticket);
        jdbc.update("INSERT INTO factura (fecha_hora, valor_total, estado, parqueadero_id, vehiculo_id, ticket_id) "
                + "VALUES (now(), ?, ?, ?, ?, ?)", valor, estado, b.parqueadero(), vehiculo, ticket);
    }
}
