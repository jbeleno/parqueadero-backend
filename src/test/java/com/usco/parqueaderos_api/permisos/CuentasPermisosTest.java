package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CuentasPermisosTest extends ApiTestBase {

    @Test
    void unUsuarioNoCreaCuentas() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        String correo = unico() + "@local.test";

        assertThat(llamar("POST", "/api/usuarios", yo, Map.of("correo", correo, "password", "clave-de-prueba",
                "personaId", yo.personaId(), "estadoId", 1, "empresaId", a.empresa())).status()).isEqualTo(403);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM usuario WHERE correo = ?", Long.class, correo)).isZero();
    }

    @Test
    void unUsuarioNoSeApropiaDeLaPersonaDeOtro() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        Cuenta otro = cuenta(b.empresa());
        Map<String, Object> propio = new HashMap<>(Map.of("correo", yo.correo(), "personaId", yo.personaId(),
                "estadoId", 1, "empresaId", a.empresa(), "confirmado", true));

        assertThat(llamar("PUT", "/api/usuarios/" + yo.id(), yo, propio).status()).isEqualTo(200);
        propio.put("personaId", otro.personaId());
        assertThat(llamar("PUT", "/api/usuarios/" + yo.id(), yo, propio).status()).isEqualTo(403);
    }

    @Test
    void unUsuarioNoEditaLaPersonaDeOtro() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        Cuenta otro = cuenta(b.empresa());
        Map<String, Object> cambio = Map.of("nombre", "Cambiado", "apellido", "Ajeno");

        assertThat(llamar("PUT", "/api/personas/" + otro.personaId(), yo, cambio).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/personas/" + yo.personaId(), yo, cambio).status()).isEqualTo(200);
        assertThat(get("/api/personas/" + otro.personaId(), root).data().path("nombre").asString()).isEqualTo("Prueba");
    }
}
