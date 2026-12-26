package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CajaTest extends ApiTestBase {

    @Test
    void unImporteQueNoEsUnNumeroNoEntraEnLaCaja() throws Exception {
        Cuenta cajero = sinRolUsuario(personal(a, OPERARIO_CAJA));
        for (Object monto : new Object[]{"NaN", "Infinity", new BigDecimal("1e999")}) {
            assertThat(llamar("POST", "/api/cajas/abrir", cajero, abrir(monto)).error()).as("%s", monto)
                    .isEqualTo("ERR_INVALID_BODY");
        }
        assertThat(llamar("POST", "/api/cajas/abrir", cajero, abrir("50000.5")).data().path("saldoCalculado").asDouble())
                .isEqualTo(50_000.5);
    }

    @Test
    void ajustarUnaCajaCerradaCorrigeSuDiferencia() throws Exception {
        Cuenta cajero = sinRolUsuario(personal(a, OPERARIO_CAJA));
        long caja = crear("/api/cajas/abrir", cajero, abrir(100_000));
        assertThat(diferencia(llamar("POST", "/api/cajas/" + caja + "/cerrar", cajero, Map.of("saldoContado", 95_000))))
                .isEqualTo(-5_000);

        assertThat(llamar("POST", "/api/cajas/" + caja + "/ajustar", root,
                Map.of("monto", -5_000, "motivo", "se dio de más en un vuelto")).status()).isEqualTo(200);
        assertThat(diferencia(get("/api/cajas/" + caja, root))).isZero();
    }

    private Map<String, Object> abrir(Object fondo) {
        return Map.of("parqueaderoId", a.parqueadero(), "fondoInicial", fondo);
    }

    private static double diferencia(Respuesta caja) {
        assertThat(caja.status()).as("%s", caja.body()).isEqualTo(200);
        return caja.data().path("diferencia").asDouble();
    }
}
