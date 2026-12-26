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
        MockHttpServletResponse respuesta = anularTicket(id, "prueba automatizada de auditoria", "navegador");

        assertThat(respuesta.getStatus()).as(respuesta.getContentAsString()).isEqualTo(200);
        assertThat(respuesta.getHeader("X-Request-Id")).isEqualTo(id);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE request_id = ?", Long.class, id)).isPositive();
    }

    @Test
    void loQueMandaElClienteNoDejaUnCambioSinRastro() throws Exception {
        String id = "front-" + unico();

        assertThat(anularTicket(id, "motivo largo ".repeat(60), "navegador ".repeat(60)).getStatus()).isEqualTo(200);

        assertThat(jdbc.queryForObject("SELECT length(user_agent) FROM audit_log WHERE request_id = ? AND tabla = 'ticket'",
                Integer.class, id)).isEqualTo(300);
    }

    private MockHttpServletResponse anularTicket(String id, String motivo, String navegador) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.patch("/api/tickets/" + ticket(a, vehiculo(null)) + "/anular")
                .header("Authorization", "Bearer " + root.token())
                .header("X-Request-Id", id)
                .header("User-Agent", navegador)
                .header("X-Motivo-Operacion", motivo)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("motivo", "prueba automatizada de auditoria"))))
                .andReturn().getResponse();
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
