package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PeticionTest extends ApiTestBase {

    @Test
    void elIdDeLaPeticionVuelveEnLaRespuestaYQuedaEnLaAuditoria() throws Exception {
        String id = "front-" + unico();
        long ticket = ticket(a, vehiculo(root.personaId()));

        MockHttpServletResponse respuesta = mvc.perform(MockMvcRequestBuilders.patch("/api/tickets/" + ticket + "/anular")
                .header("Authorization", "Bearer " + root.token())
                .header("X-Request-Id", id)
                .header("X-Motivo-Operacion", "prueba automatizada de auditoria")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("motivo", "prueba automatizada de auditoria"))))
                .andReturn().getResponse();

        assertThat(respuesta.getStatus()).as(respuesta.getContentAsString()).isEqualTo(200);
        assertThat(respuesta.getHeader("X-Request-Id")).isEqualTo(id);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE request_id = ?", Long.class, id)).isPositive();
    }

    @Test
    void unIdQueNoValeSeCambiaPorOtro() throws Exception {
        assertThat(mvc.perform(MockMvcRequestBuilders.get("/api/health").header("X-Request-Id", "a b\nc")).andReturn().getResponse()
                .getHeader("X-Request-Id")).matches("[0-9a-f-]{36}");
    }

    @Test
    void laVersionSeVeYLasMetricasNo() throws Exception {
        assertThat(get("/api/health", null).data().path("version").asString()).isNotBlank();
        assertThat(get("/actuator/prometheus", null).status()).isEqualTo(403);
        assertThat(get("/actuator/prometheus", root).status()).isEqualTo(404);
    }
}
