package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SuscripcionesTest extends ApiTestBase {

    @Test
    void dosRecargasALaVezSuman() throws Exception {
        long vehiculo = vehiculo(null);
        Map<String, Object> recarga = Map.of("vehiculoId", vehiculo, "parqueaderoId", a.parqueadero(),
                "tarifaId", a.tarifa(), "monto", 1000);
        crear("/api/saldos/abonar", root, recarga);

        assertThat(aLaVez(() -> llamar("POST", "/api/saldos/abonar", root, recarga).status())).containsOnly(200);

        assertThat(get("/api/suscripciones/vehiculo/" + vehiculo, root).data().path(0).path("saldoRestante").asDouble())
                .isEqualTo(3000);
    }

    @Test
    void losIngresosDelMesCuentanVentasYRecargas() throws Exception {
        Map<String, Object> recarga = Map.of("vehiculoId", vehiculo(null), "parqueaderoId", a.parqueadero(),
                "tarifaId", a.tarifa(), "monto", 1000);
        for (int i = 0; i < 3; i++) llamar("POST", "/api/saldos/abonar", root, recarga);
        assertThat(ingresosDelMes()).isEqualTo(3000);

        jdbc.update("UPDATE suscripcion SET fecha_creacion = fecha_creacion - interval '2 months' WHERE parqueadero_id = ?",
                a.parqueadero());
        assertThat(ingresosDelMes()).as("la venta fue hace dos meses y las recargas ahora").isEqualTo(2000);
    }

    private double ingresosDelMes() throws Exception {
        return get("/api/reportes/suscripciones/resumen?parqueaderoId=" + a.parqueadero(), root).data()
                .path("ingresosUltimoMes").asDouble();
    }

    @Test
    void laTarifaEsDelMismoParqueadero() throws Exception {
        Map<String, Object> abono = Map.of("vehiculoId", vehiculo(null), "parqueaderoId", a.parqueadero(),
                "tarifaId", b.tarifa(), "monto", 1000);

        assertThat(llamar("POST", "/api/saldos/abonar", root, abono).status()).isEqualTo(422);
    }

    @Test
    void unPuntoFijoEsDeUnaSolaSuscripcion() throws Exception {
        jdbc.update("UPDATE tarifa SET precio_mensualidad = 90000 WHERE id = ?", a.tarifa());
        long primero = vehiculo(null);
        long abono = crear("/api/suscripciones", root, compra(primero, "ABONO_PREPAGO", 1000, a.punto()));
        assertThat(aLaVez(() -> llamar("POST", "/api/suscripciones", root, compra(vehiculo(null), "MENSUAL", 90_000, a.punto()))
                .status())).containsExactly(422, 422);

        long ticket = ticketDeHaceDosHoras(primero);
        assertThat(salida(ticket).status()).isEqualTo(200);
        assertThat(estado(abono)).as("el ticket gastó todo el saldo").isEqualTo("AGOTADA");
        long segundo = vehiculo(null);
        crear("/api/suscripciones", root, compra(segundo, "MENSUAL", 90_000, a.punto()));

        assertThat(llamar("PATCH", "/api/tickets/" + ticket + "/anular", root, Map.of("motivo", "placa equivocada")).status())
                .isEqualTo(200);
        assertThat(estado(abono)).isEqualTo("ACTIVA");
        assertThat(ticket(a, segundo)).as("entra el dueño del punto").isPositive();
    }

    @Test
    void dosVentasALaVezDelMismoPuntoDejanUna() throws Exception {
        jdbc.update("UPDATE tarifa SET precio_mensualidad = 90000 WHERE id = ?", a.tarifa());

        assertThat(aLaVez(() -> llamar("POST", "/api/suscripciones", root, compra(vehiculo(null), "MENSUAL", 90_000, a.punto()))
                .status())).containsExactly(201, 422);
    }

    @Test
    void recargarUnAbonoRenuevaSuVigencia() throws Exception {
        long vehiculo = vehiculo(null);
        long abono = crear("/api/suscripciones", root, compra(vehiculo, "ABONO_PREPAGO", 1000, null));
        jdbc.update("UPDATE suscripcion SET fecha_fin = now() + interval '1 day' WHERE id = ?", abono);

        Respuesta recarga = llamar("POST", "/api/saldos/abonar", root, Map.of("vehiculoId", vehiculo,
                "parqueaderoId", a.parqueadero(), "tarifaId", a.tarifa(), "monto", 500));

        assertThat(recarga.data().path("id").asLong()).isEqualTo(abono);
        assertThat(jdbc.queryForObject("SELECT fecha_fin > now() + interval '364 days' FROM suscripcion WHERE id = ?",
                Boolean.class, abono)).isTrue();
    }

    @Test
    void recargarUnAbonoVencidoNoRecuperaElPuntoQueYaSeVendio() throws Exception {
        jdbc.update("UPDATE tarifa SET precio_mensualidad = 90000 WHERE id = ?", a.tarifa());
        long vehiculo = vehiculo(null);
        long abono = crear("/api/suscripciones", root, compra(vehiculo, "ABONO_PREPAGO", 1000, a.punto()));
        jdbc.update("UPDATE suscripcion SET fecha_fin = now() - interval '1 minute' WHERE id = ?", abono);
        long duenno = vehiculo(null);
        crear("/api/suscripciones", root, compra(duenno, "MENSUAL", 90_000, a.punto()));

        assertThat(llamar("POST", "/api/saldos/abonar", root, Map.of("vehiculoId", vehiculo,
                "parqueaderoId", a.parqueadero(), "tarifaId", a.tarifa(), "monto", 500)).data().path("id").asLong()).isEqualTo(abono);

        assertThat(jdbc.queryForObject("SELECT punto_parqueo_reservado_id FROM suscripcion WHERE id = ?", Long.class, abono)).isNull();
        assertThat(ticket(a, duenno)).as("entra quien lo compró").isPositive();
    }

    @Test
    void laQueAcabaDeVencerSeRenuevaSinEsperarAlJob() throws Exception {
        jdbc.update("UPDATE tarifa SET precio_pase_dia = 9000 WHERE id = ?", a.tarifa());
        long vehiculo = vehiculo(null);
        long pase = crear("/api/suscripciones", root, compra(vehiculo, "PASE_DIA", 9_000, a.punto()));
        assertThat(llamar("POST", "/api/suscripciones", root, compra(vehiculo, "PASE_DIA", 9_000, null)).error())
                .isEqualTo("ERR_SUSCRIPCION_DUPLICADA");
        jdbc.update("UPDATE suscripcion SET fecha_fin = now() - interval '1 minute' WHERE id = ?", pase);

        assertThat(ticket(a, vehiculo(null))).as("el punto ya no es de nadie").isPositive();
        crear("/api/suscripciones", root, compra(vehiculo, "PASE_DIA", 9_000, null));
        assertThat(estado(pase)).isEqualTo("VENCIDA");
    }

    @Test
    void unAjusteSinMontoDa400() throws Exception {
        assertThat(llamar("POST", "/api/saldos/suscripcion/1/ajustar", root, Map.of("motivo", "motivo de prueba")).status())
                .isEqualTo(400);
    }

    private Map<String, Object> compra(long vehiculo, String tipo, double monto, Long punto) {
        Map<String, Object> dto = new HashMap<>(Map.of("vehiculoId", vehiculo, "parqueaderoId", a.parqueadero(),
                "tarifaId", a.tarifa(), "tipo", tipo, "montoPagado", monto));
        dto.put("puntoParqueoReservadoId", punto);
        return dto;
    }

    private String estado(long suscripcion) {
        return jdbc.queryForObject("SELECT estado FROM suscripcion WHERE id = ?", String.class, suscripcion);
    }
}
