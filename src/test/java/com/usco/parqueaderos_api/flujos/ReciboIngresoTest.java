package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReciboIngresoTest extends ApiTestBase {

    private final String placa = unico();

    @Test
    void llevaLaPlacaLaPolizaYLoQueElClienteDeja() throws Exception {
        Respuesta config = llamar("PATCH", "/api/parqueaderos/" + a.parqueadero() + "/configuracion-recibo", root, Map.of(
                "polizaNumero", "RC-2026-77", "polizaAseguradora", "Seguros de Prueba",
                "reclamaciones", "En la administracion, de lunes a viernes de 8 a 17, con este recibo y la cedula del propietario"));
        assertThat(config.data().path("polizaNumero").asString()).isEqualTo("RC-2026-77");
        Respuesta entrada = entrar(Map.of("bienesDeclarados", "Un computador en el baul", "observacion", "placa sucia"));
        assertThat(entrada.data().path("bienesDeclarados").asString()).isEqualTo("Un computador en el baul");

        MockHttpServletResponse recibo = recibo(entrada, root);

        String texto = recibo.getContentAsString(StandardCharsets.UTF_8);
        assertThat(recibo.getContentType()).startsWith("text/plain");
        assertThat(texto).contains("RECIBO DE INGRESO", "Placa:   " + placa, "Un computador en el baul", "RC-2026-77",
                "Aseguradora: Seguros de Prueba", "$1,000 por hora");
        assertThat(texto.lines()).allSatisfy(linea -> assertThat(linea.length()).isLessThanOrEqualTo(48));
        assertThat(jdbc.queryForObject("SELECT observaciones FROM ticket WHERE id = ?", String.class,
                entrada.data().path("id").asLong())).isEqualTo("placa sucia");
    }

    @Test
    void sinPolizaNiBienesSigueSaliendo() throws Exception {
        String texto = recibo(entrar(Map.of()), root).getContentAsString(StandardCharsets.UTF_8);

        assertThat(texto).contains("Ninguno declarado").doesNotContain("Poliza", "null");
    }

    @Test
    void elDeOtraEmpresaNoSeVe() throws Exception {
        Respuesta entrada = entrar(Map.of());

        assertThat(recibo(entrada, personal(a, OPERARIO_CAJA)).getStatus()).isEqualTo(200);
        assertThat(recibo(entrada, personal(b, OPERARIO_CAJA)).getStatus()).isEqualTo(403);
        assertThat(recibo(entrada, cuenta(a.empresa(), USER)).getStatus()).isEqualTo(403);
    }

    @Test
    void elDeUnTicketViejoSaleConLosDatosDeHoy() throws Exception {
        Respuesta entrada = entrar(Map.of());
        jdbc.update("UPDATE ticket SET placa_snapshot = NULL, tipo_vehiculo_snapshot = NULL, punto_parqueo_nombre_snapshot = NULL, "
                + "tarifa_nombre_snapshot = NULL, tarifa_valor_snapshot = NULL, tarifa_unidad_snapshot = NULL WHERE id = ?",
                entrada.data().path("id").asLong());

        assertThat(recibo(entrada, root).getContentAsString(StandardCharsets.UTF_8))
                .contains("Placa:   " + placa, "$1,000 por hora").doesNotContain("null");
    }

    private Respuesta entrar(Map<String, Object> extra) throws Exception {
        Map<String, Object> dto = new HashMap<>(Map.of("parqueaderoId", a.parqueadero(), "puntoParqueoId", a.punto(),
                "tarifaId", a.tarifa(), "tipoVehiculoId", 1, "placa", placa));
        dto.putAll(extra);
        Respuesta entrada = llamar("POST", "/api/tickets/manual", root, dto);
        assertThat(entrada.status()).as(entrada.body().toString()).isEqualTo(201);
        return entrada;
    }

    private MockHttpServletResponse recibo(Respuesta entrada, Cuenta quien) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/tickets/" + entrada.data().path("id").asLong() + "/recibo-ingreso.txt")
                .header("Authorization", "Bearer " + quien.token())).andReturn().getResponse();
    }
}
