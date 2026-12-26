package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ConfiguracionParqueaderoTest extends ApiTestBase {

    @Test
    void loQueSeGuardaEsLoQueSeLee() throws Exception {
        JsonNode guardada = guardarNueva();

        JsonNode leida = get(ruta(guardada), root).data();

        assertThat(leida.path("floors")).isEqualTo(guardada.path("floors"));
        JsonNode piso = leida.path("floors").path(0);
        assertThat(nombres(piso, "sections")).containsExactly("Zona A", "Zona B");
        assertThat(piso.path("subsections").path(0).path("parentSectionId")).isEqualTo(piso.path("sections").path(0).path("id"));
        assertThat(piso.path("parkingSpots")).hasSize(2);
        assertThat(piso.path("parkingSpots").path(0).path("subsectionId")).isEqualTo(piso.path("subsections").path(0).path("id"));
        assertThat(piso.path("paths").path(0).path("type").asString()).isEqualTo("polyline");
        assertThat(piso.path("cameras").path(0).path("tipo").asString()).isEqualTo("ENTRADA");
        assertThat(piso.path("cameras").path(0).path("nx").asDouble()).isEqualTo(0.1);
    }

    @Test
    void alActualizarSeConservanLosIdsYSeArchivaLoQueFalta() throws Exception {
        JsonNode guardada = guardarNueva();
        ObjectNode cambio = (ObjectNode) guardada.deepCopy();
        ObjectNode piso = (ObjectNode) cambio.path("floors").path(0);
        String queda = piso.path("sections").path(0).path("id").asString();
        ((ArrayNode) piso.path("sections")).remove(1);
        ((ArrayNode) piso.path("parkingSpots")).remove(1);
        ((ArrayNode) piso.path("cameras")).removeAll();
        ((ObjectNode) piso.path("sections").path(0)).put("name", "Zona A2");

        Respuesta r = llamar("PUT", ruta(guardada), root, cambio);

        assertThat(r.status()).as("%s", r.body()).isEqualTo(200);
        JsonNode leido = get(ruta(guardada), root).data().path("floors").path(0);
        assertThat(nombres(leido, "sections")).containsExactly("Zona A2");
        assertThat(leido.path("sections").path(0).path("id").asString()).isEqualTo(queda);
        assertThat(leido.path("parkingSpots")).hasSize(1);
        assertThat(leido.path("cameras")).isEmpty();
        assertThat(leido.path("paths")).hasSize(1);
    }

    @Test
    void unPisoQueFaltaSeArchivaConTodoLoSuyo() throws Exception {
        JsonNode guardada = guardarNueva();
        String punto = guardada.path("floors").path(0).path("parkingSpots").path(0).path("id").asString();

        assertThat(llamar("PUT", ruta(guardada), root,
                Map.of("parkingLot", guardada.path("parkingLot"), "floors", List.of())).status()).isEqualTo(200);

        assertThat(get(ruta(guardada), root).data().path("floors")).isEmpty();
        assertThat(get("/api/puntos-parqueo/" + punto, root).data().path("estadoNombre").asString()).isEqualTo("ARCHIVADO");
        assertThat(jdbc.queryForObject("SELECT archivado_en IS NOT NULL FROM punto_parqueo WHERE id = ?", Boolean.class,
                Long.valueOf(punto))).isTrue();
    }

    @Test
    void loQueSeMueveDePisoSigueActivoSinFechaDeArchivado() throws Exception {
        JsonNode guardada = guardarNueva();
        ObjectNode cambio = (ObjectNode) guardada.deepCopy();
        ObjectNode primero = (ObjectNode) cambio.path("floors").path(0);
        ObjectNode segundo = primero.deepCopy().put("id", "f2").put("name", "Piso 2");
        for (String lista : List.of("sections", "subsections", "parkingSpots", "paths", "cameras")) {
            ((ArrayNode) primero.path(lista)).removeAll();
        }
        ((ArrayNode) cambio.path("floors")).add(segundo);

        assertThat(llamar("PUT", ruta(guardada), root, cambio).status()).isEqualTo(200);

        assertThat(jdbc.queryForObject("SELECT archivado_en IS NULL AND estado_id = 1 FROM punto_parqueo WHERE id = ?", Boolean.class,
                Long.valueOf(segundo.path("parkingSpots").path(0).path("id").asString()))).isTrue();
        assertThat(get(ruta(guardada), root).data().path("floors").path(1).path("parkingSpots")).hasSize(2);
    }

    @Test
    void unaCamaraNuevaApuntaALosPuntosQueLleganConElla() throws Exception {
        JsonNode piso = guardarNueva().path("floors").path(0);

        assertThat(piso.path("cameras").path(0).path("assignedSpots").path(0).path("spotId"))
                .isEqualTo(piso.path("parkingSpots").path(0).path("id"));
    }

    @Test
    void borrarLaConfiguracionDejaElParqueaderoVacioYActivo() throws Exception {
        JsonNode guardada = guardarNueva();

        assertThat(llamar("DELETE", ruta(guardada), root, null).status()).isEqualTo(200);

        JsonNode leida = get(ruta(guardada), root).data();
        assertThat(leida.path("floors")).isEmpty();
        assertThat(leida.path("parkingLot").path("estadoNombre").asString()).isEqualTo("ACTIVO");
    }

    @Test
    void noSeUsaLaEstructuraDeOtroParqueadero() throws Exception {
        Cuenta admin = cuenta(a.empresa(), ADMIN);
        Map<String, Object> mio = Map.of("id", a.parqueadero(), "name", "A");
        Map<String, Object> conNivelAjeno = Map.of("id", "" + b.nivel(), "name", "robado");
        Map<String, Object> conSeccionAjena = Map.of("id", "" + a.nivel(), "name", "N",
                "sections", List.of(Map.of("id", "" + b.seccion(), "name", "robada")));
        Map<String, Object> conPadreAjeno = Map.of("id", "" + a.nivel(), "name", "N",
                "subsections", List.of(Map.of("id", "nueva", "name", "SS", "parentSectionId", "" + b.seccion())));

        for (Map<String, Object> piso : List.of(conNivelAjeno, conSeccionAjena, conPadreAjeno)) {
            Respuesta r = llamar("PUT", "/api/parqueaderos/" + a.parqueadero() + "/configuracion", admin,
                    Map.of("parkingLot", mio, "floors", List.of(piso)));
            assertThat(r.status()).as("%s -> %s", piso, r.body()).isEqualTo(422);
        }

        assertThat(jdbc.queryForObject("SELECT parqueadero_id FROM nivel WHERE id = ?", Long.class, b.nivel()))
                .isEqualTo(b.parqueadero());
        assertThat(jdbc.queryForObject("SELECT parqueadero_id FROM seccion WHERE id = ?", Long.class, b.seccion()))
                .isEqualTo(b.parqueadero());
    }

    @Test
    void unAdminNoPasaSuParqueaderoAOtraEmpresa() throws Exception {
        Respuesta r = llamar("PUT", "/api/parqueaderos/" + a.parqueadero() + "/configuracion", cuenta(a.empresa(), ADMIN),
                Map.of("parkingLot", Map.of("name", "A", "empresaId", b.empresa()), "floors", List.of()));

        assertThat(r.status()).isEqualTo(403);
    }

    @Test
    void unaPeticionIncompletaDa400() throws Exception {
        assertThat(llamar("POST", "/api/parqueaderos/configuracion", root, Map.of()).status()).isEqualTo(400);
        assertThat(llamar("PUT", "/api/parqueaderos/" + a.parqueadero() + "/configuracion", root, Map.of()).status())
                .isEqualTo(400);
        assertThat(llamar("PUT", "/api/parqueaderos/" + a.parqueadero() + "/configuracion", root,
                Map.of("parkingLot", Map.of("name", "A", "horaInicio", "25:99"))).status()).isEqualTo(400);
        assertThat(llamar("PUT", "/api/parqueaderos/" + a.parqueadero() + "/configuracion", root,
                Map.of("parkingLot", Map.of("name", "A"), "floors", List.of(Map.of("id", "f", "name", "F",
                        "subsections", List.of(Map.of("id", "x", "name", "X", "parentSectionId", "no-existe")))))).status())
                .isEqualTo(400);
    }

    private JsonNode guardarNueva() throws Exception {
        List<Map<String, Object>> cuadro = List.of(Map.of("x", 0, "y", 0), Map.of("x", 9, "y", 0), Map.of("x", 9, "y", 9));
        Map<String, Object> piso = Map.of("id", "f1", "name", "Piso 1",
                "sections", List.of(Map.of("id", "s1", "name", "Zona A", "acronym", "A", "coordinates", cuadro),
                        Map.of("id", "s2", "name", "Zona B", "coordinates", cuadro)),
                "subsections", List.of(Map.of("id", "ss1", "name", "A1", "parentSectionId", "s1", "coordinates", cuadro,
                        "parkingSpots", 2)),
                "parkingSpots", List.of(punto("p1"), punto("p2")),
                "paths", List.of(Map.of("id", "c1", "type", "polyline", "coordinates", cuadro)),
                "cameras", List.of(Map.of("id", "k1", "name", "Entrada", "parentSectionId", "s1", "tipo", "ENTRADA",
                        "nx", 0.1, "ny", 0.1, "nw", 0.2, "nh", 0.2, "assignedSpots", List.of(Map.of("spotId", "p1")))));
        Respuesta r = llamar("POST", "/api/parqueaderos/configuracion", root, Map.of(
                "parkingLot", Map.of("name", "Config " + unico(), "empresaId", a.empresa(), "ciudadId", 1,
                        "tipoParqueaderoId", 1, "horaInicio", "06:00", "horaFin", "22:00"),
                "floors", List.of(piso)));
        assertThat(r.status()).as("%s", r.body()).isEqualTo(201);
        return r.data();
    }

    private static Map<String, Object> punto(String id) {
        Map<String, Object> esquina = Map.of("x", 1, "y", 1);
        return Map.of("id", id, "subsectionId", "ss1", "acronym", id.toUpperCase(), "coordinates",
                Map.of("topLeft", esquina, "topRight", esquina, "bottomLeft", esquina, "bottomRight", esquina));
    }

    private static String ruta(JsonNode config) {
        return "/api/parqueaderos/" + config.path("parkingLot").path("id").asLong() + "/configuracion";
    }

    private static List<String> nombres(JsonNode piso, String lista) {
        List<String> nombres = new ArrayList<>();
        piso.path(lista).forEach(n -> nombres.add(n.path("name").asString()));
        return nombres;
    }
}
