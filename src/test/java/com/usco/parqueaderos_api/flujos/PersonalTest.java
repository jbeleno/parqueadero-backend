package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Poner y quitar personal de un parqueadero. */
class PersonalTest extends ApiTestBase {

    @Test
    void quienSeAsignaTrabajaDesdeYaYQuienSeQuitaDejaDeHacerlo() throws Exception {
        Cuenta admin = cuenta(a.empresa(), ADMIN);
        Cuenta cajero = cuenta(a.empresa(), OPERARIO_CAJA);
        String cajas = "/api/cajas/parqueadero/" + a.parqueadero();
        assertThat(get(cajas, cajero).status()).isEqualTo(403);

        assertThat(asignar(admin, cajero, OPERARIO_CAJA).data().path("rolNombre").asString()).isEqualTo("OPERARIO_CAJA");
        assertThat(get(cajas, cajero).status()).as("con el mismo token").isEqualTo(200);

        String ruta = "/api/admin/asignaciones/usuario/" + cajero.id() + "/parqueadero/" + a.parqueadero() + "/rol/" + OPERARIO_CAJA;
        assertThat(llamar("DELETE", ruta + "?motivo=corto", admin, null).error()).isEqualTo("ERR_MISSING_FIELDS");
        assertThat(llamar("DELETE", ruta + "?motivo=termina su contrato", admin, null).status()).isEqualTo(200);
        assertThat(get(cajas, cajero).status()).isEqualTo(403);

        var historial = get("/api/admin/asignaciones/usuario/" + cajero.id(), admin).data();
        assertThat(historial).hasSize(1);
        assertThat(historial.path(0).path("activo").asBoolean()).isFalse();
        assertThat(asignar(admin, cajero, OPERARIO_CAJA).data().path("activo").asBoolean()).as("vuelve").isTrue();
    }

    @Test
    void soloSeAsignanRolesDeParqueaderoYEnLaEmpresaPropia() throws Exception {
        Cuenta persona = cuenta(a.empresa());
        assertThat(asignar(root, persona, SUPER_ADMIN).error()).isEqualTo("ERR_ROL_NO_ASIGNABLE");
        assertThat(asignar(cuenta(b.empresa(), ADMIN), persona, OPERARIO_CAJA).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/admin/asignaciones", root, Map.of()).error()).isEqualTo("ERR_MISSING_FIELDS");
    }

    private Respuesta asignar(Cuenta quien, Cuenta aQuien, long rol) throws Exception {
        return llamar("POST", "/api/admin/asignaciones", quien,
                Map.of("usuarioId", aQuien.id(), "parqueaderoId", a.parqueadero(), "rolId", rol));
    }
}
