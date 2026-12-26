package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** La numeración que autoriza la DIAN. */
class ResolucionesTest extends ApiTestBase {

    @Test
    void laPrimeraEsLaPrincipalYNumeraDesdeElInicioDeSuRango() throws Exception {
        long primera = crear("/api/resoluciones-dian", root, resolucion("SETP", 990));
        long segunda = crear("/api/resoluciones-dian", root, resolucion("FE", 1));
        assertThat(principal()).isEqualTo(primera);
        assertThat(factura()).isEqualTo("SETP990");

        assertThat(llamar("PATCH", "/api/resoluciones-dian/" + segunda + "/marcar-principal", root, null).status()).isEqualTo(200);
        assertThat(principal()).isEqualTo(segunda);
        assertThat(factura()).isEqualTo("FE1");
    }

    @Test
    void ningunNumeroSaleDelRangoAutorizado() throws Exception {
        Map<String, Object> mal = resolucion("SETP", 990);
        mal.put("consecutivoActual", 3);
        long id = crear("/api/resoluciones-dian", root, mal);
        assertThat(factura()).as("con un consecutivo anterior al rango").isEqualTo("SETP990");

        assertThat(llamar("PUT", "/api/resoluciones-dian/" + id, root, resolucion("SETP", 5000)).status()).isEqualTo(200);
        assertThat(factura()).as("tras corregir el rango").isEqualTo("SETP5000");
    }

    @Test
    void unaArchivadaNoSeEditaNiVuelveASerPrincipal() throws Exception {
        long id = crear("/api/resoluciones-dian", root, resolucion("SETP", 1));
        String ruta = "/api/resoluciones-dian/" + id;
        assertThat(llamar("PATCH", ruta + "/archivar?motivo=ya no se usa esta", root, null).status()).isEqualTo(200);

        assertThat(llamar("PUT", ruta, root, resolucion("SETP", 1)).error()).isEqualTo("ERR_RESOLUCION_ARCHIVADA");
        assertThat(llamar("PATCH", ruta + "/marcar-principal", root, null).error()).isEqualTo("ERR_RESOLUCION_ARCHIVADA");
        assertThat(get(ruta, root).data().path("estadoCalculado").asString()).isEqualTo("ARCHIVADA");
        assertThat(get("/api/resoluciones-dian/parqueadero/" + a.parqueadero() + "/principal", root).status()).isEqualTo(404);
    }

    private long principal() throws Exception {
        return get("/api/resoluciones-dian/parqueadero/" + a.parqueadero() + "/principal", root).data().path("id").asLong();
    }

    private String factura() throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo(null));
        assertThat(salida(ticket).status()).isEqualTo(200);
        return jdbc.queryForObject("SELECT prefijo || consecutivo FROM factura WHERE ticket_id = ?", String.class, ticket);
    }

    private Map<String, Object> resolucion(String prefijo, long desde) {
        return new HashMap<>(Map.of("parqueaderoId", a.parqueadero(), "numeroResolucion", unico(), "nombre", "Resolución",
                "fechaResolucion", "2026-01-01", "vigenteDesde", "2026-01-01", "vigenteHasta", "2099-01-01",
                "prefijo", prefijo, "rangoInicial", desde, "rangoFinal", desde + 1000));
    }
}
