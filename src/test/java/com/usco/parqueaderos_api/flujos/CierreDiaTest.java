package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Cada peso cobrado sale en el cierre de un día, y de uno solo. */
class CierreDiaTest extends ApiTestBase {

    private static final double TOTAL = 10_000;

    private long factura;

    @BeforeEach
    void facturaSinPagar() throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(salida(ticket).status()).isEqualTo(200);
        factura = jdbc.queryForObject("SELECT id FROM factura WHERE ticket_id = ?", Long.class, ticket);
        jdbc.update("UPDATE factura SET valor_total = ? WHERE id = ?", TOTAL, factura);
    }

    @Test
    void unaTransferenciaCuentaElDiaEnQueSeConfirma() throws Exception {
        long pago = porConfirmar();
        jdbc.update("UPDATE pago SET fecha_hora = fecha_hora - interval '1 day' WHERE id = ?", pago);
        assertThat(conciliar(pago, "COMPLETADO").status()).isEqualTo(200);

        JsonNode cierre = cierreDeHoy();
        assertThat(cierre.path("totalCobrado").asDouble()).isEqualTo(TOTAL);
        assertThat(cierre.path("totalOtros").asDouble()).isEqualTo(TOTAL);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ANULADO", "FALLIDO", "PENDIENTE"})
    void unPagoRecuperadoSigueEnElDiaEnQueSeCobro(String mientras) throws Exception {
        long pago = pagar(TOTAL, "NEQUI").data().path("id").asLong();
        jdbc.update("UPDATE pago SET fecha_hora = fecha_hora - interval '1 day' WHERE id = ?", pago);
        assertThat(conciliar(pago, mientras).status()).isEqualTo(200);
        assertThat(conciliar(pago, "COMPLETADO").status()).isEqualTo(200);

        assertThat(cierreDeHoy().path("totalCobrado").asDouble()).isZero();
    }

    @Test
    void elQueSeCorrigioElMismoDiaCuentaCuandoLlega() throws Exception {
        long pago = pagar(TOTAL, "NEQUI").data().path("id").asLong();
        assertThat(conciliar(pago, "FALLIDO").status()).isEqualTo(200);
        jdbc.update("UPDATE pago SET fecha_hora = fecha_hora - interval '1 day' WHERE id = ?", pago);
        assertThat(conciliar(pago, "COMPLETADO").status()).isEqualTo(200);

        assertThat(cierreDeHoy().path("totalCobrado").asDouble()).isEqualTo(TOTAL);
    }

    @Test
    void elQueSeAnuloSinHaberseCobradoCuentaCuandoLlega() throws Exception {
        long pago = porConfirmar();
        jdbc.update("UPDATE pago SET fecha_hora = fecha_hora - interval '1 day' WHERE id = ?", pago);
        assertThat(conciliar(pago, "ANULADO").status()).isEqualTo(200);
        assertThat(conciliar(pago, "COMPLETADO").status()).isEqualTo(200);

        assertThat(cierreDeHoy().path("totalCobrado").asDouble()).isEqualTo(TOTAL);
    }

    @Test
    void elCierreSeparaLoCobradoPorMetodo() throws Exception {
        pagar(1_000, "EFECTIVO");
        pagar(2_000, "TARJETA_CREDITO");
        pagar(3_000, "NEQUI");
        long anulado = pagar(4_000, "EFECTIVO").data().path("id").asLong();
        llamar("PATCH", "/api/pagos/" + anulado + "/anular", root, Map.of("motivo", "billete falso devuelto"));

        JsonNode cierre = cierreDeHoy();
        assertThat(List.of(cierre.path("totalCobrado").asDouble(), cierre.path("totalEfectivo").asDouble(),
                cierre.path("totalTarjeta").asDouble(), cierre.path("totalOtros").asDouble()))
                .containsExactly(6_000.0, 1_000.0, 2_000.0, 3_000.0);
    }

    @Test
    void loPendienteDescuentaLoYaPagado() throws Exception {
        pagar(6_000, "NEQUI");

        assertThat(cierreDeHoy().path("totalPendiente").asDouble()).isEqualTo(4_000);
    }

    private JsonNode cierreDeHoy() throws Exception {
        return llamar("POST", "/api/reportes/cierre-dia/generar?parqueaderoId=" + a.parqueadero()
                + "&fecha=" + LocalDate.now(), root, null).data();
    }

    private long porConfirmar() throws Exception {
        return crear("/api/pagos", root, Map.of("facturaId", factura, "monto", TOTAL, "metodo", "TRANSFERENCIA", "estado", "PENDIENTE"));
    }

    private Respuesta conciliar(long pago, String estado) throws Exception {
        return llamar("PUT", "/api/pagos/" + pago, root, Map.of("facturaId", factura, "monto", TOTAL,
                "metodo", "TRANSFERENCIA", "estado", estado));
    }

    private Respuesta pagar(double monto, String metodo) throws Exception {
        return llamar("POST", "/api/pagos", root, Map.of("facturaId", factura, "monto", monto, "metodo", metodo));
    }
}
