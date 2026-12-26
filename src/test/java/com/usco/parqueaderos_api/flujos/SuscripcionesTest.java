package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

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
    void laTarifaEsDelMismoParqueadero() throws Exception {
        Map<String, Object> abono = Map.of("vehiculoId", vehiculo(null), "parqueaderoId", a.parqueadero(),
                "tarifaId", b.tarifa(), "monto", 1000);

        assertThat(llamar("POST", "/api/saldos/abonar", root, abono).status()).isEqualTo(422);
    }

    @Test
    void unAjusteSinMontoDa400() throws Exception {
        assertThat(llamar("POST", "/api/saldos/suscripcion/1/ajustar", root, Map.of("motivo", "motivo de prueba")).status())
                .isEqualTo(400);
    }
}
