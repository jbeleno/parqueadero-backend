package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EstructuraPermisosTest extends ApiTestBase {

    @Test
    void elPersonalNoLeeLaConfiguracionDeOtraEmpresa() throws Exception {
        Cuenta operario = personal(a, OPERARIO_CAJA);
        for (String ruta : new String[]{"/configuracion", "/configuracion-recibo"}) {
            assertThat(get("/api/parqueaderos/" + b.parqueadero() + ruta, operario).status()).as(ruta).isEqualTo(403);
            assertThat(get("/api/parqueaderos/" + a.parqueadero() + ruta, operario).status()).as(ruta).isEqualTo(200);
        }
        assertThat(get("/api/puntos-parqueo/parqueadero/" + b.parqueadero(), operario).status()).isEqualTo(403);
        assertThat(get("/api/puntos-parqueo/parqueadero/" + a.parqueadero(), operario).status()).isEqualTo(200);
    }

    @Test
    void elAdminDeParqueaderoNoMueveNadaAOtraEmpresa() throws Exception {
        Cuenta encargado = personal(a, ADMIN_PARQUEADERO);

        assertThat(llamar("PUT", "/api/niveles/" + a.nivel(), encargado,
                Map.of("nombre", "N", "parqueaderoId", b.parqueadero(), "estadoId", 1)).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/secciones/" + a.seccion(), encargado, Map.of("nombre", "S",
                "parqueaderoId", a.parqueadero(), "nivelId", b.nivel(), "estadoId", 1)).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/secciones", encargado, Map.of("nombre", "S",
                "parqueaderoId", a.parqueadero(), "nivelId", b.nivel(), "estadoId", 1)).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/sub-secciones/" + a.subSeccion(), encargado,
                Map.of("nombre", "SS", "seccionId", b.seccion(), "estadoId", 1)).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/puntos-parqueo/" + a.punto(), encargado, Map.of("nombre", "P",
                "subSeccionId", b.subSeccion(), "tipoPuntoParqueoId", 1, "estadoId", 1)).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/niveles/" + a.nivel(), encargado,
                Map.of("nombre", "N", "parqueaderoId", a.parqueadero(), "estadoId", 1)).status()).isEqualTo(200);
    }
}
