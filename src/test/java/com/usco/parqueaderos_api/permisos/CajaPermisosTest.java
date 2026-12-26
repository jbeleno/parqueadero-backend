package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CajaPermisosTest extends ApiTestBase {

    @Test
    void elPersonalNoVeNiMueveCajasDeOtraEmpresa() throws Exception {
        Cuenta cajeroB = sinRolUsuario(personal(b, OPERARIO_CAJA));
        Cuenta cajeroA = personal(a, OPERARIO_CAJA);
        Cuenta encargadoA = personal(a, ADMIN_PARQUEADERO);
        long caja = crear("/api/cajas/abrir", cajeroB, Map.of("parqueaderoId", b.parqueadero(), "fondoInicial", 100));
        Map<String, Object> movimiento = Map.of("monto", 10, "motivo", "movimiento de prueba");

        assertThat(get("/api/cajas/" + caja, cajeroA).status()).isEqualTo(403);
        assertThat(get("/api/cajas/" + caja + "/movimientos", cajeroA).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/cajas/" + caja + "/retirar", encargadoA, movimiento).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/cajas/" + caja + "/depositar", encargadoA, movimiento).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/cajas/" + caja + "/cerrar", encargadoA, Map.of("saldoContado", 0)).status())
                .isEqualTo(403);
        assertThat(get("/api/cajas/" + caja, cajeroB).data().path("estado").asString()).isEqualTo("ABIERTA");
        assertThat(get("/api/cajas/" + caja + "/movimientos", cajeroB).status()).isEqualTo(200);
    }
}
