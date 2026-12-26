package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TarifasTest extends ApiTestBase {

    @Test
    void laFranjaCambiaElPrecioYQuitarlaLoDevuelve() throws Exception {
        long franja = crear("/api/tarifas/franjas", root, franja("00:00", "23:59:59", 4000));
        assertThat(get("/api/tarifas/franjas/por-tarifa/" + a.tarifa(), root).ids()).containsExactly(franja);
        assertThat(cobrado()).isEqualTo(8000);

        assertThat(llamar("DELETE", "/api/tarifas/franjas/" + franja, root, null).status()).isEqualTo(200);
        assertThat(cobrado()).isEqualTo(2000);
    }

    @Test
    void elEncargadoPoneFranjasEnSuParqueadero() throws Exception {
        Map<String, Object> franja = franja("08:00", "10:00", 500);
        long id = crear("/api/tarifas/franjas", personal(a, ADMIN_PARQUEADERO), franja);
        assertThat(llamar("POST", "/api/tarifas/franjas", personal(b, ADMIN_PARQUEADERO), franja).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/tarifas/franjas", personal(a, OPERARIO_CAJA), franja).status()).isEqualTo(403);
        assertThat(llamar("DELETE", "/api/tarifas/franjas/" + id, personal(b, ADMIN_PARQUEADERO), null).status()).isEqualTo(403);
        assertThat(llamar("DELETE", "/api/tarifas/franjas/" + id, personal(a, ADMIN_PARQUEADERO), null).status()).isEqualTo(200);
    }

    @Test
    void unaFranjaNecesitaHorasYPrecio() throws Exception {
        Map<String, Object> sinFin = new HashMap<>(franja("08:00", "10:00", 1));
        sinFin.remove("horaFin");
        assertThat(llamar("POST", "/api/tarifas/franjas", root, sinFin).error()).isEqualTo("ERR_MISSING_FIELDS");
        assertThat(llamar("POST", "/api/tarifas/franjas", root, franja("08:00", "10:00", 0)).error()).isEqualTo("ERR_INVALID_VALUE");
    }

    @Test
    void unaUnidadDesconocidaNoSeGuarda() throws Exception {
        Map<String, Object> tarifa = Map.of("nombre", "Rara", "valor", 1000, "unidad", "Semana",
                "parqueaderoId", a.parqueadero(), "tipoVehiculoId", 1);
        assertThat(llamar("POST", "/api/tarifas", root, tarifa).error()).isEqualTo("ERR_TARIFA_UNIDAD_DESCONOCIDA");
        assertThat(llamar("PUT", "/api/tarifas/" + a.tarifa(), root, tarifa).error()).isEqualTo("ERR_TARIFA_UNIDAD_DESCONOCIDA");
    }

    @Test
    void loQueSeCobraNoLlevaCentavos() throws Exception {
        jdbc.update("UPDATE tarifa SET valor = 33.33 WHERE id = ?", a.tarifa());
        assertThat(cobrado()).isEqualTo(67);
    }

    private double cobrado() throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo(null));
        jdbc.update("UPDATE ticket SET fecha_hora_entrada = fecha_hora_entrada + interval '5 minutes' WHERE id = ?", ticket);
        return salida(ticket).data().path("montoCalculado").asDouble();
    }

    private Map<String, Object> franja(String desde, String hasta, double valor) {
        return Map.of("tarifaId", a.tarifa(), "nombre", "Especial", "horaInicio", desde, "horaFin", hasta, "valor", valor);
    }
}
