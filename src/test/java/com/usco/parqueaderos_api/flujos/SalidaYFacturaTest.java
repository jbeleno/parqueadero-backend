package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SalidaYFacturaTest extends ApiTestBase {

    @Test
    void laSalidaCobradaEmiteSuFactura() throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo(null));

        Respuesta salida = salida(ticket);

        assertThat(salida.status()).as("%s", salida.body()).isEqualTo(200);
        assertThat(salida.data().path("montoCalculado").asDouble()).isPositive();
        assertThat(jdbc.queryForList("SELECT estado || ' ' || origen FROM factura WHERE ticket_id = ?", String.class, ticket))
                .containsExactly("PENDIENTE AUTO");
    }

    @Test
    void conLaResolucionAgotadaElCarroSaleYSeFactura() throws Exception {
        resolucion(1, 10, 10);
        long ticket = ticketDeHaceDosHoras(vehiculo(null));

        assertThat(salida(ticket).status()).isEqualTo(200);
        jdbc.update("DELETE FROM factura WHERE ticket_id = ?", ticket);
        Respuesta manual = llamar("POST", "/api/facturas", root, porTicket(ticket));

        assertThat(manual.status()).as("%s", manual.body()).isEqualTo(201);
    }

    @Test
    void anularUnTicketCobradoConSaldoDevuelveElSaldo() throws Exception {
        long vehiculo = vehiculo(null);
        long suscripcion = crear("/api/saldos/abonar", root, Map.of("vehiculoId", vehiculo,
                "parqueaderoId", a.parqueadero(), "tarifaId", a.tarifa(), "monto", 50_000));
        long ticket = ticketDeHaceDosHoras(vehiculo);
        assertThat(salida(ticket).status()).isEqualTo(200);
        assertThat(saldo(suscripcion)).isLessThan(50_000);

        assertThat(llamar("PATCH", "/api/tickets/" + ticket + "/anular", root,
                Map.of("motivo", "el cliente perdió el ticket")).status()).isEqualTo(200);

        assertThat(saldo(suscripcion)).isEqualTo(50_000);
    }

    @Test
    void dosSalidasALaVezDescuentanUnaSola() throws Exception {
        long vehiculo = vehiculo(null);
        long suscripcion = crear("/api/saldos/abonar", root, Map.of("vehiculoId", vehiculo,
                "parqueaderoId", a.parqueadero(), "tarifaId", a.tarifa(), "monto", 50_000));
        long ticket = ticketDeHaceDosHoras(vehiculo);

        List<Integer> estados = aLaVez(() -> salida(ticket).status());

        assertThat(estados).containsExactly(200, 400);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM movimiento_saldo WHERE suscripcion_id = ? AND tipo = 'CONSUMO'",
                Long.class, suscripcion)).isEqualTo(1);
    }

    @Test
    void dosPagosALaVezNoSuperanLaFactura() throws Exception {
        long factura = facturaPendiente();
        Double total = jdbc.queryForObject("SELECT valor_total FROM factura WHERE id = ?", Double.class, factura);

        List<Integer> estados = aLaVez(() -> llamar("POST", "/api/pagos", root,
                Map.of("facturaId", factura, "monto", total, "metodo", "NEQUI")).status());

        assertThat(estados).containsExactly(201, 409);
        assertThat(jdbc.queryForObject("SELECT sum(monto) FROM pago WHERE factura_id = ?", Double.class, factura))
                .isEqualTo(total);
    }

    @Test
    void elTicketUsaUnaTarifaDeSuParqueadero() throws Exception {
        Respuesta r = llamar("POST", "/api/tickets", root, Map.of("vehiculoId", vehiculo(null),
                "puntoParqueoId", a.punto(), "tarifaId", b.tarifa(), "parqueaderoId", a.parqueadero()));

        assertThat(r.status()).as("%s", r.body()).isEqualTo(422);
    }

    @Test
    void nadieAbreUnTicketEnElPuntoDeOtroParqueadero() throws Exception {
        Respuesta r = llamar("POST", "/api/tickets", root, Map.of("vehiculoId", vehiculo(null),
                "puntoParqueoId", b.punto(), "tarifaId", a.tarifa(), "parqueaderoId", a.parqueadero()));

        assertThat(r.status()).as("%s", r.body()).isIn(403, 422);
    }

    @Test
    void laFacturaLlevaElSiguienteNumeroDeLaResolucion() throws Exception {
        resolucion(1, 1000, 0);
        long primero = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(salida(primero).status()).isEqualTo(200);
        long segundo = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(salida(segundo).status()).isEqualTo(200);

        assertThat(jdbc.queryForList("SELECT prefijo || consecutivo FROM factura WHERE parqueadero_id = ? ORDER BY id",
                String.class, a.parqueadero())).containsExactly("POS1", "POS2");
    }

    @Test
    void facturarAManoTrasLaSalidaDevuelveLaQueYaSalio() throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(salida(ticket).status()).isEqualTo(200);

        Respuesta manual = llamar("POST", "/api/facturas", root, porTicket(ticket));

        assertThat(manual.status()).isEqualTo(201);
        assertThat(jdbc.queryForList("SELECT id FROM factura WHERE ticket_id = ?", Long.class, ticket))
                .containsExactly(manual.data().path("id").asLong());
        llamar("POST", "/api/pagos", root, Map.of("facturaId", manual.data().path("id").asLong(),
                "monto", manual.data().path("valorTotal").asDouble(), "metodo", "NEQUI"));
        assertThat(llamar("POST", "/api/facturas", root, porTicket(ticket)).error()).isEqualTo("ERR_INVOICE_DUPLICATE");
    }

    @Test
    void siElSaldoNoAlcanzaSeFacturaLoQueFalta() throws Exception {
        long vehiculo = vehiculo(null);
        crear("/api/saldos/abonar", root, Map.of("vehiculoId", vehiculo,
                "parqueaderoId", a.parqueadero(), "tarifaId", a.tarifa(), "monto", 500));
        long ticket = ticketDeHaceDosHoras(vehiculo);

        double monto = salida(ticket).data().path("montoCalculado").asDouble();

        assertThat(jdbc.queryForObject("SELECT valor_total FROM factura WHERE ticket_id = ?", Double.class, ticket))
                .isEqualTo(monto - 500);
    }

    @Test
    void elConvenioDescuentaAntesDeGastarElSaldo() throws Exception {
        long vehiculo = vehiculo(null);
        long suscripcion = crear("/api/saldos/abonar", root, Map.of("vehiculoId", vehiculo,
                "parqueaderoId", a.parqueadero(), "tarifaId", a.tarifa(), "monto", 50_000));
        long ticket = ticketDeHaceDosHoras(vehiculo);
        long convenio = crear("/api/convenios", root, Map.of("parqueaderoId", a.parqueadero(),
                "nombreComercio", "Tienda", "tipoDescuento", "MONTO_FIJO", "valorDescuento", 600));
        crear("/api/convenios/validacion-compra", root,
                Map.of("ticketId", ticket, "convenioId", convenio, "montoCompra", 20_000));

        double monto = salida(ticket).data().path("montoCalculado").asDouble();

        assertThat(monto).as("dos horas largas a 1000 menos 600").isIn(1400.0, 2400.0);
        assertThat(saldo(suscripcion)).isEqualTo(50_000 - monto);
    }

    @Test
    void anularUnTicketSinPagarAnulaSuFactura() throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(salida(ticket).status()).isEqualTo(200);

        llamar("PATCH", "/api/tickets/" + ticket + "/anular", root, Map.of("motivo", "se cobró al vehículo equivocado"));

        assertThat(jdbc.queryForObject("SELECT estado FROM factura WHERE ticket_id = ?", String.class, ticket)).isEqualTo("ANULADA");
    }

    @Test
    void seRecuperanLasFacturasQueFaltan() throws Exception {
        long conFactura = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(salida(conFactura).status()).isEqualTo(200);
        long sinFactura = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(salida(sinFactura).status()).isEqualTo(200);
        jdbc.update("UPDATE factura SET estado = 'ANULADA' WHERE ticket_id = ?", sinFactura);
        String ruta = "/api/admin/backfill/facturas-faltantes?parqueaderoId=" + a.parqueadero() + "&desde=" + LocalDate.now().minusDays(1)
                + "&hasta=" + LocalDate.now().plusDays(1);

        Respuesta ensayo = get(ruta, root);
        assertThat(ensayo.data().path("candidatos").asInt()).as("%s", ensayo.body()).isEqualTo(1);
        assertThat(ensayo.data().path("creadas").asInt()).isZero();
        assertThat(ensayo.data().path("tickets").path(0).path("ticketId").asLong()).isEqualTo(sinFactura);

        assertThat(llamar("POST", ruta, root, null).data().path("creadas").asInt()).isEqualTo(1);
        assertThat(llamar("POST", ruta, root, null).data().path("candidatos").asInt()).isZero();
        assertThat(get(ruta, cuenta(a.empresa(), ADMIN)).status()).isEqualTo(403);
        assertThat(llamar("POST", ruta.replace("" + LocalDate.now().minusDays(1), "2020-01-01"), root, null).error())
                .isEqualTo("ERR_INVALID_RANGE");
    }

    private long facturaPendiente() throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(salida(ticket).status()).isEqualTo(200);
        List<Long> auto = jdbc.queryForList("SELECT id FROM factura WHERE ticket_id = ?", Long.class, ticket);
        return auto.isEmpty() ? crear("/api/facturas", root, porTicket(ticket)) : auto.getFirst();
    }

    private Map<String, Object> porTicket(long ticket) {
        return Map.of("ticketId", ticket, "parqueaderoId", a.parqueadero(),
                "vehiculoId", jdbc.queryForObject("SELECT vehiculo_id FROM ticket WHERE id = ?", Long.class, ticket));
    }

    private double saldo(long suscripcion) {
        return jdbc.queryForObject("SELECT saldo_restante FROM suscripcion WHERE id = ?", Double.class, suscripcion);
    }

    private void resolucion(int desde, int hasta, int ultimo) throws Exception {
        Map<String, Object> dto = new HashMap<>(Map.of("parqueaderoId", a.parqueadero(), "numeroResolucion", unico(),
                "fechaResolucion", LocalDate.now().toString(), "rangoInicial", desde, "rangoFinal", hasta,
                "vigenteDesde", LocalDate.now().toString(), "vigenteHasta", LocalDate.now().plusYears(1).toString(),
                "nombre", "Resolución de prueba", "consecutivoActual", ultimo, "tipoResolucion", "POS"));
        dto.put("prefijo", "POS");
        crear("/api/resoluciones-dian", root, dto);
    }
}
