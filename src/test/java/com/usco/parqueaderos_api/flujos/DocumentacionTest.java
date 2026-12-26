package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentacionTest extends ApiTestBase {

    @Test
    void cadaRutaDiceQueSesionPideYComoFalla() throws Exception {
        String texto = mvc.perform(MockMvcRequestBuilders.get("/api-docs")).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        Files.writeString(Path.of("target/openapi.json"), texto);
        JsonNode api = json.readTree(texto);

        List<String> abiertas = new ArrayList<>();
        api.path("paths").properties().forEach(ruta -> ruta.getValue().properties().forEach(metodo -> {
            String cual = metodo.getKey() + " " + ruta.getKey();
            JsonNode operacion = metodo.getValue();
            assertThat(operacion.path("tags").path(0).asString()).as(cual).isNotBlank().doesNotContain("controller");
            assertThat(operacion.at("/responses/200/content").has("*/*")).as(cual).isFalse();
            if (operacion.path("security").isMissingNode()) abiertas.add(ruta.getKey());
            else assertThat(operacion.path("responses").has("403")).as(cual).isTrue();
        }));

        assertThat(abiertas).containsExactlyInAnyOrder("/api/health", "/api/auth/registro", "/api/auth/login",
                "/api/auth/refresh", "/api/auth/confirmar-cuenta", "/api/auth/reenviar-confirmacion",
                "/api/auth/olvide-password", "/api/auth/verificar-pin", "/api/auth/resetear-password");
        for (String ruta : abiertas) {
            String metodo = ruta.equals("/api/health") ? "GET" : "POST";
            assertThat(llamar(metodo, ruta, null, null).status()).as(ruta).isNotEqualTo(403);
        }
    }

    @Test
    void unaEntradaDocumentaSuEstadoSusCabecerasYSuPorque() throws Exception {
        JsonNode api = json.readTree(mvc.perform(MockMvcRequestBuilders.get("/api-docs")).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8));
        JsonNode entrada = api.path("paths").path("/api/tickets/manual").path("post");

        assertThat(entrada.path("description").asString()).startsWith("Entrada por placa");
        assertThat(entrada.path("responses").propertyNames()).contains("201", "400", "403", "409", "422").doesNotContain("200");
        assertThat(entrada.path("parameters").findValuesAsString("name")).contains("Idempotency-Key", "X-Motivo-Operacion");
        assertThat(api.at("/components/responses/REGLA/content/application~1json/example/errorCode").asString()).startsWith("ERR_");
    }
}
