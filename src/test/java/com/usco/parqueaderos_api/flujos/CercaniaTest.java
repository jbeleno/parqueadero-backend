package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CercaniaTest extends ApiTestBase {

    /** Un punto propio en mitad del océano, para que otros tests no aparezcan alrededor. */
    private final double lat = -10 - Math.random() * 30;
    private final double lng = -140 + Math.random() * 30;

    @Test
    void salenPorDistanciaLosQueCabenEnElRadio() throws Exception {
        ubicar(b, 0.02);
        ubicar(a, 0.01);

        JsonNode cerca = get(ruta(3_000), root).data();

        assertThat(ids(cerca)).containsExactly(a.parqueadero(), b.parqueadero());
        assertThat(cerca.path(0).path("distanciaMetros").asLong()).isBetween(1_090L, 1_120L);
        assertThat(cerca.path(0).path("parqueadero").path("puntosDisponibles").asInt()).isEqualTo(1);
        assertThat(ids(get(ruta(1_500), root).data())).containsExactly(a.parqueadero());
    }

    @Test
    void conCupoQuitaLosLlenos() throws Exception {
        ubicar(a, 0.01);
        ubicar(b, 0.02);
        ticket(a, vehiculo(null));

        assertThat(ids(get(ruta(3_000) + "&conCupo=true", root).data())).containsExactly(b.parqueadero());
    }

    @Test
    void soloLosAbiertosACualquieraYLosDeSuEmpresa() throws Exception {
        ubicar(a, 0.01);
        ubicar(b, 0.02);
        Map<String, Object> publico = parqueaderoNuevo(1, "Público " + unico());
        publico.putAll(Map.of("latitud", lat + 0.005, "longitud", lng));
        long abierto = crear("/api/parqueaderos", root, publico);

        assertThat(ids(get(ruta(3_000), cuenta(b.empresa(), USER)).data())).containsExactly(abierto, b.parqueadero());
        assertThat(ids(get(ruta(3_000), personal(a, OPERARIO_CAJA)).data())).containsExactly(abierto, a.parqueadero());
    }

    @Test
    void losArchivadosNoSalen() throws Exception {
        ubicar(a, 0.01);
        jdbc.update("UPDATE parqueadero SET estado_id = 3 WHERE id = ?", a.parqueadero());

        assertThat(ids(get(ruta(3_000), root).data())).isEmpty();
    }

    @Test
    void unaBusquedaSinPuntoOFueraDeRangoDa400() throws Exception {
        assertThat(get("/api/parqueaderos/cercanos?lng=1", root).status()).isEqualTo(400);
        assertThat(get("/api/parqueaderos/cercanos?lat=91&lng=1", root).status()).isEqualTo(400);
        assertThat(get(ruta(0), root).status()).isEqualTo(400);
        assertThat(get("/api/parqueaderos/cercanos?lat=x&lng=1", root).status()).isEqualTo(400);
    }

    private void ubicar(Sede sede, double alNorte) {
        jdbc.update("UPDATE parqueadero SET latitud = ?, longitud = ? WHERE id = ?", lat + alNorte, lng, sede.parqueadero());
    }

    private String ruta(int radio) {
        return "/api/parqueaderos/cercanos?lat=" + lat + "&lng=" + lng + "&radio=" + radio;
    }

    private static List<Long> ids(JsonNode cercanos) {
        List<Long> ids = new ArrayList<>();
        cercanos.forEach(cercano -> ids.add(cercano.path("parqueadero").path("id").asLong()));
        return ids;
    }
}
