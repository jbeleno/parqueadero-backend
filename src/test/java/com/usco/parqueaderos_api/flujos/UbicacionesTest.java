package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class UbicacionesTest extends ApiTestBase {

    @Test
    void paisDepartamentoYCiudadSeCreanCambianYBorran() throws Exception {
        long pais = crear("/api/paises", root, Map.of("nombre", "País " + unico(), "acronimo", "XX"));
        long departamento = crear("/api/departamentos", root, Map.of("nombre", "Depto", "pais", Map.of("id", pais)));
        long ciudad = crear("/api/ciudades", root, Map.of("nombre", "Ciudad", "departamento", Map.of("id", departamento)));

        assertThat(get("/api/departamentos/pais/" + pais, root).ids()).containsExactly(departamento);
        assertThat(get("/api/ciudades/departamento/" + departamento, root).ids()).containsExactly(ciudad);
        assertThat(llamar("PUT", "/api/ciudades/" + ciudad, root, Map.of("nombre", "Otra")).data().path("departamentoNombre")
                .asString()).as("sin departamento conserva el suyo").isEqualTo("Depto");

        assertThat(llamar("DELETE", "/api/paises/" + pais, root, null).status()).as("en uso").isEqualTo(409);
        for (String ruta : new String[]{"/api/ciudades/" + ciudad, "/api/departamentos/" + departamento, "/api/paises/" + pais}) {
            assertThat(llamar("DELETE", ruta, root, null).status()).as(ruta).isEqualTo(204);
            assertThat(get(ruta, root).status()).as(ruta).isEqualTo(404);
        }
    }

    @Test
    void crearNoPisaElQueYaExisteConEseId() throws Exception {
        long primero = crear("/api/paises", root, Map.of("nombre", "Primero " + unico()));
        String nombre = get("/api/paises/" + primero, root).data().path("nombre").asString();

        assertThat(crear("/api/paises", root, Map.of("id", primero, "nombre", "Segundo " + unico()))).isNotEqualTo(primero);
        assertThat(get("/api/paises/" + primero, root).data().path("nombre").asString()).isEqualTo(nombre);
        assertThat(llamar("POST", "/api/paises", cuenta(a.empresa(), ADMIN), Map.of("nombre", "X")).status()).isEqualTo(403);
    }
}
