package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

class MotivoObligatorioTest extends ApiTestBase {

    @Test
    void sinElMotivoResponde400ConElMensaje() throws Exception {
        var respuesta = mvc.perform(patch("/api/parqueaderos/" + a.parqueadero() + "/archivar")
                        .header("Authorization", "Bearer " + root.token()))
                .andReturn().getResponse();

        assertThat(respuesta.getStatus()).isEqualTo(400);
        assertThat(respuesta.getContentType()).isEqualTo(MediaType.APPLICATION_JSON_VALUE);
        var body = json.readTree(respuesta.getContentAsString());
        assertThat(body.path("errorCode").asString()).isEqualTo("ERR_MOTIVO_OBLIGATORIO");
        assertThat(body.path("message").asString()).contains("X-Motivo-Operacion");
        assertThat(body.path("timestamp").asString()).isNotBlank();
    }

    @Test
    void enUnaRutaQueNoExisteNoPideMotivo() throws Exception {
        var respuesta = mvc.perform(patch("/api/no-existe").header("Authorization", "Bearer " + root.token()))
                .andReturn().getResponse();

        assertThat(respuesta.getStatus()).isEqualTo(404);
    }
}
