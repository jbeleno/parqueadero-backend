package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EmpresasPermisosTest extends ApiTestBase {

    @Test
    void unUsuarioNoCreaNiCambiaEmpresasNiParqueaderos() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        Map<String, Object> empresa = Map.of("nombre", "Tomada " + unico(), "estadoId", 1);
        Map<String, Object> parqueadero = parqueaderoNuevo(b.empresa(), "Tomado " + unico());

        assertThat(llamar("POST", "/api/empresas", yo, empresa).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/empresas/" + b.empresa(), yo, empresa).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/parqueaderos", yo, parqueadero).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/parqueaderos/" + b.parqueadero(), yo, parqueadero).status()).isEqualTo(403);
    }

    @Test
    void elAdminDeParqueaderoSoloCambiaElSuyo() throws Exception {
        Cuenta encargado = personal(a, ADMIN_PARQUEADERO);

        assertThat(llamar("PUT", "/api/parqueaderos/" + b.parqueadero(), encargado,
                parqueaderoNuevo(b.empresa(), "Tomado")).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/parqueaderos/" + a.parqueadero(), encargado,
                parqueaderoNuevo(b.empresa(), "Regalado")).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/parqueaderos/" + a.parqueadero(), encargado,
                parqueaderoNuevo(a.empresa(), "Renombrado " + unico())).status()).isEqualTo(200);
    }
}
