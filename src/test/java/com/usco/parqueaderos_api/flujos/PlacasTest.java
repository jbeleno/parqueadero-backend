package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Dos fichas viejas de la misma placa, una con guion y otra sin él. */
class PlacasTest extends ApiTestBase {

    private final String junta = "Z" + unico(), conGuion = "Z-" + junta.substring(1);
    private long laDelGuion, laJunta;

    @BeforeEach
    void dosFichas() throws Exception {
        laDelGuion = vehiculo(null);
        laJunta = vehiculo(null);
        jdbc.update("UPDATE vehiculo SET placa = ? WHERE id = ?", conGuion, laDelGuion);
        jdbc.update("UPDATE vehiculo SET placa = ? WHERE id = ?", junta, laJunta);
    }

    @Test
    void entraLaFichaQueSeEscribio() throws Exception {
        assertThat(entrar(conGuion.toLowerCase())).isEqualTo(laDelGuion);
        assertThat(entrar(junta)).isEqualTo(laJunta);
    }

    @Test
    void cadaUnaSeEditaSinChocarConLaOtra() throws Exception {
        Respuesta editada = llamar("PUT", "/api/vehiculos/" + laDelGuion, root,
                Map.of("placa", conGuion, "tipoVehiculoId", 1, "color", "Rojo"));
        assertThat(editada.status()).isEqualTo(200);
        assertThat(editada.data().path("placa").asString()).isEqualTo(conGuion);

        assertThat(llamar("PUT", "/api/vehiculos/" + vehiculo(null), root,
                Map.of("placa", junta, "tipoVehiculoId", 1)).status()).isEqualTo(409);
    }

    private long entrar(String placa) throws Exception {
        return jdbc.queryForObject("SELECT vehiculo_id FROM ticket WHERE id = ?", Long.class,
                crear("/api/tickets/manual", root, Map.of("placa", placa, "tipoVehiculoId", 1, "tarifaId", a.tarifa(),
                        "parqueaderoId", a.parqueadero(), "puntoParqueoId", punto(a.subSeccion()))));
    }
}
