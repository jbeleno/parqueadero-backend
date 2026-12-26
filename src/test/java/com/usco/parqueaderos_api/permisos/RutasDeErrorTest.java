package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RutasDeErrorTest extends ApiTestBase {

    @Test
    void unaRutaQueNoExisteDa404YUnMetodoEquivocado405() throws Exception {
        for (String metodo : new String[]{"GET", "POST"}) {
            Respuesta r = llamar(metodo, "/api/no-existe", root, null);
            assertThat(r.status()).as(metodo).isEqualTo(404);
            assertThat(r.body().path("errorCode").asString()).isEqualTo("ERR_NOT_FOUND");
        }
        Respuesta r = llamar("DELETE", "/api/parqueaderos", root, null);
        assertThat(r.status()).isEqualTo(405);
        assertThat(r.body().path("success").asBoolean()).isFalse();
        assertThat(r.body().path("errorCode").asString()).isEqualTo("ERR_METHOD_NOT_ALLOWED");
    }
}
