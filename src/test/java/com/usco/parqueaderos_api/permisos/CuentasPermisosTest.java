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

    @Test
    void nadieUsaElDocumentoDeLosInvitadosNiElNombreDeLaEmpresaPublica() throws Exception {
        Cuenta cliente = cuenta(a.empresa());
        Map<String, Object> datos = Map.of("nombre", "X", "apellido", "X", "numeroDocumento", "sistema_invitado ");
        assertThat(llamar("POST", "/api/personas", cliente, datos).error()).isEqualTo("ERR_DOCUMENTO_RESERVADO");
        assertThat(llamar("PUT", "/api/personas/" + cliente.personaId(), cliente, datos).error()).isEqualTo("ERR_DOCUMENTO_RESERVADO");
        assertThat(llamar("POST", "/api/auth/registro", null, Map.of("nombre", "X", "apellido", "X", "tipoDocumento", "CC",
                "numeroDocumento", "SISTEMA_INVITADO", "correo", unico().toLowerCase() + "@local.test", "password", CLAVE)).error())
                .isEqualTo("ERR_DOCUMENTO_RESERVADO");

        assertThat(llamar("PUT", "/api/empresas/" + a.empresa(), cuenta(a.empresa(), ADMIN),
                Map.of("nombre", "PÚBLICO", "estadoId", 1)).error()).isEqualTo("ERR_NOMBRE_RESERVADO");
    }

    @Test
    void unDocumentoRepetidoNoRompeElRegistro() throws Exception {
        String documento = unico();
        for (int i = 0; i < 2; i++) {
            crear("/api/personas", root, Map.of("nombre", "X", "apellido", "X", "numeroDocumento", documento));
        }
        assertThat(llamar("POST", "/api/auth/registro", null, Map.of("nombre", "X", "apellido", "X", "tipoDocumento", "CC",
                "numeroDocumento", documento, "correo", unico().toLowerCase() + "@local.test", "password", CLAVE)).status())
                .isEqualTo(422);
    }

}
