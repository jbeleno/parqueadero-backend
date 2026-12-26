package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class UsuariosPermisosTest extends ApiTestBase {

    private static final String NUEVA = "otra-clave-larga";

    @Test
    void unAdminNoEditaAUnSuperAdminDeSuEmpresa() throws Exception {
        Cuenta admin = cuenta(a.empresa(), ADMIN);
        Cuenta superAdmin = cuenta(a.empresa(), SUPER_ADMIN);
        Cuenta empleado = cuenta(a.empresa());

        assertThat(editar(superAdmin, admin, Map.of("password", NUEVA)).status()).isEqualTo(403);
        assertThat(entra(superAdmin, CLAVE)).isTrue();
        assertThat(editar(empleado, admin, Map.of("password", NUEVA)).status()).isEqualTo(200);
        assertThat(entra(empleado, NUEVA)).isTrue();
    }

    @Test
    void cambiarLaPropiaContrasenaPideLaActual() throws Exception {
        for (Cuenta cuenta : new Cuenta[]{cuenta(a.empresa()), cuenta(a.empresa(), ADMIN)}) {
            assertThat(editar(cuenta, cuenta, Map.of()).status()).as("sin tocar la contraseña").isEqualTo(200);
            assertThat(editar(cuenta, cuenta, Map.of("password", NUEVA)).status()).isEqualTo(422);
            assertThat(editar(cuenta, cuenta, Map.of("password", NUEVA, "passwordActual", "no-es-esta")).status()).isEqualTo(422);
            assertThat(entra(cuenta, CLAVE)).isTrue();
            assertThat(editar(cuenta, cuenta, Map.of("password", NUEVA, "passwordActual", CLAVE)).status()).isEqualTo(200);
            assertThat(entra(cuenta, NUEVA)).isTrue();
        }
    }

    @Test
    void cambiarLaContrasenaDeOtroCierraSusSesiones() throws Exception {
        Cuenta empleado = cuenta(a.empresa());
        String refresco = llamar("POST", "/api/auth/login", null, Map.of("correo", empleado.correo(), "password", CLAVE))
                .data().path("refreshToken").asString();

        editar(empleado, cuenta(a.empresa(), ADMIN), Map.of("password", NUEVA));

        assertThat(llamar("POST", "/api/auth/refresh", null, Map.of("refreshToken", refresco)).status()).isEqualTo(422);
    }

    @Test
    void unAdminCreaCuentasEnSuEmpresa() throws Exception {
        Cuenta admin = cuenta(a.empresa(), ADMIN);
        Map<String, Object> nueva = Map.of("correo", unico().toLowerCase() + "@local.test", "password", CLAVE,
                "personaId", cuenta(a.empresa()).personaId(), "estadoId", 1);

        assertThat(llamar("POST", "/api/usuarios", admin, nueva).data().path("empresaId").asLong()).isEqualTo(a.empresa());
    }

    @Test
    void unAdminNoSePoneLaPersonaDeOtraEmpresa() throws Exception {
        Cuenta admin = cuenta(a.empresa(), ADMIN);
        Cuenta empleado = cuenta(a.empresa());
        Cuenta ajena = cuenta(b.empresa());

        assertThat(llamar("POST", "/api/usuarios", admin, Map.of("correo", unico().toLowerCase() + "@local.test",
                "password", CLAVE, "personaId", ajena.personaId(), "estadoId", 1)).status()).isEqualTo(403);
        assertThat(editar(empleado, admin, Map.of("personaId", ajena.personaId())).status()).isEqualTo(403);
        assertThat(editar(empleado, admin, Map.of("personaId", admin.personaId())).status()).isEqualTo(200);
    }

    private Respuesta editar(Cuenta cuenta, Cuenta quien, Map<String, Object> cambios) throws Exception {
        Map<String, Object> dto = new HashMap<>(Map.of("correo", cuenta.correo(), "personaId", cuenta.personaId(), "estadoId", 1));
        dto.putAll(cambios);
        return llamar("PUT", "/api/usuarios/" + cuenta.id(), quien, dto);
    }

    private boolean entra(Cuenta cuenta, String clave) throws Exception {
        return llamar("POST", "/api/auth/login", null, Map.of("correo", cuenta.correo(), "password", clave)).status() == 200;
    }
}
