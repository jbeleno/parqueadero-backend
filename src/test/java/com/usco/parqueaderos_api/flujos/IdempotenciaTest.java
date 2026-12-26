package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class IdempotenciaTest extends ApiTestBase {

    private long vehiculo;
    private String clave;

    @BeforeEach
    void otraClave() throws Exception {
        vehiculo = vehiculo(null);
        clave = "recarga-" + unico();
    }

    @Test
    void repetirUnaRecargaDevuelveLaPrimeraRespuestaSinSumarOtra() throws Exception {
        MockHttpServletResponse primera = recargar(root, 5_000);
        MockHttpServletResponse segunda = recargar(root, 5_000);

        assertThat(primera.getStatus()).as(primera.getContentAsString()).isEqualTo(200);
        assertThat(primera.getHeader("Idempotent-Replayed")).isNull();
        assertThat(segunda.getHeader("Idempotent-Replayed")).isEqualTo("true");
        assertThat(segunda.getStatus()).isEqualTo(200);
        assertThat(segunda.getContentType()).isEqualTo(primera.getContentType());
        assertThat(segunda.getContentAsString()).isEqualTo(primera.getContentAsString());
        assertThat(saldo()).isEqualTo(5_000);
    }

    @Test
    void dosALaVezConLaMismaClaveRecarganUnaSolaVez() throws Exception {
        List<Integer> estados = aLaVez(() -> recargar(root, 5_000).getStatus());

        assertThat(estados).first().isEqualTo(200);
        assertThat(estados).last().isIn(200, 409);
        assertThat(saldo()).isEqualTo(5_000);
    }

    @Test
    void laMismaClaveConOtroCuerpoSeRechaza() throws Exception {
        recargar(root, 5_000);

        MockHttpServletResponse otra = recargar(root, 9_000);

        assertThat(otra.getStatus()).isEqualTo(422);
        assertThat(otra.getContentAsString()).contains("ERR_IDEMPOTENCY_KEY_REUSED");
        assertThat(saldo()).isEqualTo(5_000);
    }

    @Test
    void trasUnErrorLaClaveSirveParaReintentar() throws Exception {
        assertThat(recargar(root, -1).getStatus()).isEqualTo(400);
        assertThat(recargar(root, 5_000).getStatus()).isEqualTo(200);
    }

    @Test
    void laClaveEsDeCadaCuenta() throws Exception {
        recargar(root, 5_000);

        assertThat(recargar(cuenta(a.empresa(), ADMIN), 5_000).getHeader("Idempotent-Replayed")).isNull();
        assertThat(saldo()).isEqualTo(10_000);
    }

    @Test
    void laQueSeCortoAMediasNoSeRepiteSola() throws Exception {
        recargar(root, 5_000);
        jdbc.update("UPDATE peticion_idempotente SET estado_http = NULL WHERE clave = ?", clave);

        MockHttpServletResponse otra = recargar(root, 5_000);

        assertThat(otra.getStatus()).isEqualTo(409);
        assertThat(otra.getContentAsString()).contains("ERR_IDEMPOTENCY_IN_PROGRESS");
    }

    private MockHttpServletResponse recargar(Cuenta quien, double monto) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/saldos/abonar")
                .header("Authorization", "Bearer " + quien.token())
                .header("X-Motivo-Operacion", "prueba automatizada de recargas")
                .header("Idempotency-Key", clave)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("vehiculoId", vehiculo, "parqueaderoId", a.parqueadero(),
                        "tarifaId", a.tarifa(), "monto", monto)))).andReturn().getResponse();
    }

    private double saldo() {
        return jdbc.queryForObject("SELECT sum(saldo_restante) FROM suscripcion WHERE vehiculo_id = ?", Double.class, vehiculo);
    }
}
