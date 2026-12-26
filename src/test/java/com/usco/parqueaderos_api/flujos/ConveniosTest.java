package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ConveniosTest extends ApiTestBase {

    @Test
    void unaCompraQueNoDescuentaSeRechazaYNoTapaLaBuena() throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(comprar(ticket, convenio(Map.of()), 10_000).status()).isEqualTo(201);

        long conMinimo = convenio(Map.of("montoMinimoCompra", 50_000));
        long vencido = convenio(Map.of("fechaFinVigencia", "2020-01-01T00:00:00"));
        long inactivo = convenio(Map.of("activo", false));
        for (long convenio : new long[]{conMinimo, vencido, inactivo}) {
            assertThat(comprar(ticket, convenio, 10_000).error()).isEqualTo("ERR_CONVENIO_NO_APLICA");
        }

        double sinDescuento = salida(ticketDeOtraPlaza()).data().path("montoCalculado").asDouble();
        assertThat(salida(ticket).data().path("montoCalculado").asDouble()).isEqualTo(sinDescuento - 600);
    }

    @Test
    void unConvenioSeCreaConNombreYConSuVigenciaAlDerecho() throws Exception {
        Map<String, Object> datos = datos();
        datos.put("tipoDescuento", "monto_fijo");
        assertThat(llamar("POST", "/api/convenios", root, datos).status()).isEqualTo(201);

        datos.putAll(Map.of("fechaInicioVigencia", "2027-02-01T00:00:00", "fechaFinVigencia", "2027-01-01T00:00:00"));
        assertThat(llamar("POST", "/api/convenios", root, datos).error()).isEqualTo("ERR_VALIDATION");

        Map<String, Object> sinNombre = datos();
        sinNombre.remove("nombreComercio");
        assertThat(llamar("POST", "/api/convenios", root, sinNombre).error()).isEqualTo("ERR_VALIDATION");
    }

    private long ticketDeOtraPlaza() throws Exception {
        long ticket = crear("/api/tickets", root, Map.of("vehiculoId", vehiculo(null), "puntoParqueoId", punto(a.subSeccion()),
                "tarifaId", a.tarifa(), "parqueaderoId", a.parqueadero()));
        jdbc.update("UPDATE ticket SET fecha_hora_entrada = fecha_hora_entrada - interval '2 hours' WHERE id = ?", ticket);
        return ticket;
    }

    private Respuesta comprar(long ticket, long convenio, int monto) throws Exception {
        return llamar("POST", "/api/convenios/validacion-compra", root,
                Map.of("ticketId", ticket, "convenioId", convenio, "montoCompra", monto));
    }

    private long convenio(Map<String, Object> ademas) throws Exception {
        Map<String, Object> datos = datos();
        datos.putAll(ademas);
        return crear("/api/convenios", root, datos);
    }

    private Map<String, Object> datos() {
        return new HashMap<>(Map.of("parqueaderoId", a.parqueadero(), "nombreComercio", "Tienda",
                "tipoDescuento", "MONTO_FIJO", "valorDescuento", 600));
    }
}
