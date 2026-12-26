package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdministracionDeCuentasTest extends ApiTestBase {

    @Test
    void elListadoDeAdministracionSoloTraeLaPropiaEmpresa() throws Exception {
        Cuenta admin = cuenta(a.empresa(), ADMIN);
        Cuenta ajena = cuenta(b.empresa());

        assertThat(get("/api/admin/usuarios?size=500", admin).data().path("content"))
                .isNotEmpty().allSatisfy(u -> assertThat(u.path("correo").asString()).isEqualTo(admin.correo()));
        assertThat(get("/api/admin/usuarios?size=500&sortBy=correo", root).data().path("content").size()).isGreaterThan(1);
        assertThat(get("/api/admin/usuarios?sortBy=no_existe", root).status()).isEqualTo(400);
        assertThat(get("/api/admin/usuarios/" + ajena.id() + "/roles", admin).status()).isEqualTo(403);
        assertThat(get("/api/admin/usuarios/" + ajena.id() + "/roles", root).data()).hasSize(1);
    }
}
