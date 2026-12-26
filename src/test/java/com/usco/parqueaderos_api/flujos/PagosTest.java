package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PagosTest extends ApiTestBase {

    private static final double TOTAL = 10_000;

    private long vehiculo;
    private long factura;

    @BeforeEach
    void facturaSinPagar() throws Exception {
        vehiculo = vehiculo(null);
        factura = factura(vehiculo, TOTAL);
    }

    @Test
    void unMontoQueNoCabeSeRechaza() throws Exception {
        assertThat(pagar(root, 0, "EFECTIVO").status()).isEqualTo(400);
        assertThat(pagar(root, -100, "EFECTIVO").status()).isEqualTo(400);
        assertThat(pagar(root, TOTAL + 1, "EFECTIVO").error()).isEqualTo("ERR_INSUFFICIENT_FUNDS");
        assertThat(pagar(root, TOTAL, "TRUEQUE").error()).isEqualTo("ERR_INVALID_PAYMENT_METHOD");
        assertThat(pagar(cuenta(a.empresa()), TOTAL, "EFECTIVO").status()).isEqualTo(403);
    }

    @Test
    void laFacturaQuedaPagadaCuandoSeCubreEntera() throws Exception {
        assertThat(pagar(root, 4_000, "NEQUI").status()).isEqualTo(201);
        assertThat(estado()).isEqualTo("PENDIENTE");

        assertThat(pagar(root, 6_000, "NEQUI").status()).isEqualTo(201);
        assertThat(estado()).isEqualTo("PAGADA");
        assertThat(pagar(root, 1, "NEQUI").error()).isEqualTo("ERR_INVOICE_ALREADY_PAID");
    }

    @Test
    void laFechaDelPagoLaPoneElServidor() throws Exception {
        Respuesta pago = llamar("POST", "/api/pagos", root, Map.of("facturaId", factura, "monto", 1_000,
                "metodo", "NEQUI", "fechaHora", "1970-01-01T00:00:00"));

        assertThat(pago.data().path("fechaHora").asString()).startsWith(LocalDate.now().toString());
    }

    @Test
    void anularUnPagoDejaLaFacturaPendiente() throws Exception {
        long pago = pagar(root, TOTAL, "NEQUI").data().path("id").asLong();
        String ruta = "/api/pagos/" + pago + "/anular";

        assertThat(llamar("PATCH", ruta, cuenta(a.empresa(), ADMIN), Map.of("motivo", "contracargo del banco")).status())
                .isEqualTo(403);
        assertThat(llamar("PATCH", ruta, root, Map.of("motivo", "corto")).error()).isEqualTo("ERR_MISSING_FIELDS");
        assertThat(llamar("PATCH", ruta, root, Map.of("motivo", "contracargo del banco")).data().path("estado").asString())
                .isEqualTo("ANULADO");
        assertThat(estado()).isEqualTo("PENDIENTE");
        assertThat(llamar("PATCH", ruta, root, Map.of("motivo", "contracargo del banco")).error()).isEqualTo("ERR_PAGO_YA_ANULADO");
    }

    @Test
    void elEfectivoEntraEnLaCajaYSaleSiSeAnulaElPago() throws Exception {
        Cuenta cajero = sinRolUsuario(personal(a, OPERARIO_CAJA));
        long caja = crear("/api/cajas/abrir", cajero, Map.of("parqueaderoId", a.parqueadero(), "fondoInicial", 50_000));

        long pago = pagar(cajero, TOTAL, "EFECTIVO").data().path("id").asLong();
        assertThat(saldoCalculado(caja)).isEqualTo(50_000 + TOTAL);

        llamar("PATCH", "/api/pagos/" + pago + "/anular", root, Map.of("motivo", "se cobró dos veces"));
        assertThat(saldoCalculado(caja)).isEqualTo(50_000);
    }

    @Test
    void laDeudaSumaLoPendienteDeCadaVehiculo() throws Exception {
        factura(vehiculo, 3_000);
        long otro = vehiculo(null);
        factura(otro, 7_000);
        Cuenta admin = cuenta(a.empresa(), ADMIN);

        Respuesta morosos = get("/api/vehiculos/morosos", admin);

        assertThat(morosos.data().valueStream().map(deuda -> deuda.path("vehiculoId").asLong())).containsExactly(vehiculo, otro);
        assertThat(morosos.data().path(0).path("totalAdeudado").asDouble()).isEqualTo(TOTAL + 3_000);
        assertThat(get("/api/vehiculos/" + vehiculo + "/deuda", admin).data().path("cantidadFacturas").asInt()).isEqualTo(2);
        assertThat(get("/api/vehiculos/" + vehiculo + "/deuda", cuenta(b.empresa(), ADMIN)).data().path("cantidadFacturas").asInt())
                .as("cada empresa ve lo que le deben a ella").isZero();
        assertThat(get("/api/vehiculos/morosos", cuenta(a.empresa())).status()).isEqualTo(403);
    }

    @Test
    void unaFacturaAMedioPagarNoCaeConSuTicket() throws Exception {
        long pago = pagar(root, 6_000, "NEQUI").data().path("id").asLong();
        String ruta = "/api/tickets/" + ticket() + "/anular";
        Map<String, Object> motivo = Map.of("motivo", "se cobró al vehículo equivocado");

        assertThat(llamar("PATCH", ruta, root, motivo).error()).isEqualTo("ERR_FACTURA_CON_PAGOS");
        assertThat(estado()).isEqualTo("PENDIENTE");

        llamar("PATCH", "/api/pagos/" + pago + "/anular", root, motivo);
        assertThat(llamar("PATCH", ruta, root, motivo).status()).isEqualTo(200);
        assertThat(estado()).isEqualTo("ANULADA");
    }

    @Test
    void devolverElDineroDeUnTicketAnuladoNoDejaDeuda() throws Exception {
        long pago = pagar(root, TOTAL, "NEQUI").data().path("id").asLong();
        Map<String, Object> motivo = Map.of("motivo", "se cobró al vehículo equivocado");
        assertThat(llamar("PATCH", "/api/tickets/" + ticket() + "/anular", root, motivo).status()).isEqualTo(200);
        assertThat(estado()).as("el dinero sigue dentro").isEqualTo("PAGADA");

        llamar("PATCH", "/api/pagos/" + pago + "/anular", root, motivo);

        assertThat(estado()).isEqualTo("ANULADA");
        assertThat(get("/api/vehiculos/" + vehiculo + "/deuda", root).data().path("totalAdeudado").asDouble()).isZero();
    }

    @Test
    void loYaPagadoNoCuentaComoDeuda() throws Exception {
        pagar(root, 6_000, "NEQUI");

        assertThat(get("/api/vehiculos/" + vehiculo + "/deuda", root).data().path("totalAdeudado").asDouble()).isEqualTo(4_000);
        assertThat(get("/api/vehiculos/morosos", cuenta(a.empresa(), ADMIN)).data().path(0).path("totalAdeudado").asDouble())
                .isEqualTo(4_000);
        JsonNode facturacion = get("/api/reportes/facturacion?parqueaderoId=" + a.parqueadero() + "&desde="
                + LocalDate.now().minusDays(1) + "&hasta=" + LocalDate.now(), root).data();
        assertThat(facturacion.path("totalPagado").asDouble()).isEqualTo(6_000);
        assertThat(facturacion.path("totalPendiente").asDouble()).isEqualTo(4_000);
        assertThat(link(TOTAL).error()).isEqualTo("ERR_INVALID_AMOUNT");
        assertThat(link(4_000).status()).isEqualTo(200);
        assertThat(cierreDeHoy().path("totalPendiente").asDouble()).isEqualTo(4_000);
    }

    @Test
    void confirmarDosTransferenciasNoCobraDeMas() throws Exception {
        long una = porConfirmar();
        long otra = porConfirmar();
        assertThat(conciliar(una, "completado").status()).isEqualTo(200);
        assertThat(conciliar(otra, "COMPLETADO").error()).isEqualTo("ERR_INSUFFICIENT_FUNDS");
        assertThat(conciliar(otra, "FALLIDO").status()).isEqualTo(200);
        assertThat(estado()).isEqualTo("PAGADA");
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

    @Test
    void unPagoRecuperadoSigueEnElDiaEnQueSeCobro() throws Exception {
        long pago = pagar(root, TOTAL, "NEQUI").data().path("id").asLong();
        jdbc.update("UPDATE pago SET fecha_hora = fecha_hora - interval '1 day' WHERE id = ?", pago);
        assertThat(conciliar(pago, "ANULADO").status()).isEqualTo(200);
        assertThat(conciliar(pago, "COMPLETADO").status()).isEqualTo(200);

        assertThat(cierreDeHoy().path("totalCobrado").asDouble()).isZero();
    }

    @Test
    void elCierreSeparaLoCobradoPorMetodo() throws Exception {
        pagar(root, 1_000, "EFECTIVO");
        pagar(root, 2_000, "TARJETA_CREDITO");
        pagar(root, 3_000, "NEQUI");
        long anulado = pagar(root, 4_000, "EFECTIVO").data().path("id").asLong();
        llamar("PATCH", "/api/pagos/" + anulado + "/anular", root, Map.of("motivo", "billete falso devuelto"));

        JsonNode cierre = cierreDeHoy();
        assertThat(List.of(cierre.path("totalCobrado").asDouble(), cierre.path("totalEfectivo").asDouble(),
                cierre.path("totalTarjeta").asDouble(), cierre.path("totalOtros").asDouble()))
                .containsExactly(6_000.0, 1_000.0, 2_000.0, 3_000.0);
    }

    @Test
    void unaFacturaConPagosNoSeAnula() throws Exception {
        Map<String, Object> anulada = Map.of("estado", "ANULADA", "ticketId", ticket(), "parqueaderoId", a.parqueadero(),
                "vehiculoId", vehiculo);
        long pago = pagar(root, 4_000, "NEQUI").data().path("id").asLong();
        assertThat(llamar("PUT", "/api/facturas/" + factura, root, anulada).error()).isEqualTo("ERR_FACTURA_CON_PAGOS");
        assertThat(estado()).isEqualTo("PENDIENTE");

        llamar("PATCH", "/api/pagos/" + pago + "/anular", root, Map.of("motivo", "devuelto al cliente"));
        assertThat(llamar("PUT", "/api/facturas/" + factura, root, anulada).status()).isEqualTo(200);
        assertThat(estado()).isEqualTo("ANULADA");
    }

    @Test
    void unaTransferenciaNoSeConfirmaSobreUnaFacturaAnulada() throws Exception {
        long pago = porConfirmar();
        assertThat(llamar("PATCH", "/api/tickets/" + ticket() + "/anular", root,
                Map.of("motivo", "se cobró al vehículo equivocado")).status()).isEqualTo(200);

        assertThat(conciliar(pago, "COMPLETADO").error()).isEqualTo("ERR_INVOICE_VOID");
        assertThat(conciliar(pago, "FALLIDO").status()).isEqualTo(200);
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

    private Respuesta link(double monto) throws Exception {
        return llamar("POST", "/api/pagos/link-pago", root, Map.of("facturaId", factura, "monto", monto));
    }

    private long ticket() {
        return jdbc.queryForObject("SELECT ticket_id FROM factura WHERE id = ?", Long.class, factura);
    }

    private long factura(long vehiculo, double total) throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo);
        assertThat(salida(ticket).status()).isEqualTo(200);
        jdbc.update("UPDATE factura SET valor_total = ? WHERE ticket_id = ?", total, ticket);
        return jdbc.queryForObject("SELECT id FROM factura WHERE ticket_id = ?", Long.class, ticket);
    }

    private Respuesta pagar(Cuenta quien, double monto, String metodo) throws Exception {
        return llamar("POST", "/api/pagos", quien, Map.of("facturaId", factura, "monto", monto, "metodo", metodo));
    }

    private String estado() {
        return jdbc.queryForObject("SELECT estado FROM factura WHERE id = ?", String.class, factura);
    }

    private double saldoCalculado(long caja) {
        return jdbc.queryForObject("SELECT saldo_calculado FROM caja WHERE id = ?", Double.class, caja);
    }
}
