package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogosTest extends ApiTestBase {

    private static final String GENEROS = "/api/admin/catalogos/generos";

    private Cuenta adminA, adminB;

    @BeforeEach
    void administradores() throws Exception {
        adminA = cuenta(a.empresa(), ADMIN);
        adminB = cuenta(b.empresa(), ADMIN);
    }

    @Test
    void loPropioDeUnaEmpresaSoloLoVeYLoCambiaElla() throws Exception {
        long propio = crear(GENEROS, adminB, genero());

        assertThat(get(GENEROS + "/" + propio, adminB).data().path("empresaId").asLong()).isEqualTo(b.empresa());
        assertThat(get("/api/catalogos/generos", adminB).ids()).contains(propio);
        assertThat(get("/api/catalogos/generos", adminA).ids()).doesNotContain(propio);
        assertThat(get(GENEROS, adminA).ids()).doesNotContain(propio);
        assertThat(get(GENEROS + "/" + propio, adminA).status()).isEqualTo(403);
        assertThat(llamar("PUT", GENEROS + "/" + propio, adminA, Map.of("nombre", "Ajeno")).status()).isEqualTo(403);
        assertThat(llamar("PATCH", GENEROS + "/" + propio + "/archivar", adminA, null).status()).isEqualTo(403);

        assertThat(llamar("PATCH", GENEROS + "/" + propio + "/archivar", adminB, null).status()).isEqualTo(200);
        assertThat(get("/api/catalogos/generos", adminB).ids()).doesNotContain(propio);
    }

    @Test
    void loComunLoEditaSoloSuperAdminYCadaEmpresaEligeSiLoAcepta() throws Exception {
        long comun = crear(GENEROS, root, genero());

        assertThat(llamar("PUT", GENEROS + "/" + comun, adminA, Map.of("nombre", "Otro")).status()).isEqualTo(403);
        assertThat(llamar("PUT", GENEROS + "/" + comun, root, Map.of("nombre", "Otro")).data().path("nombre").asString())
                .isEqualTo("Otro");

        assertThat(llamar("PUT", "/api/empresa-catalogos/generos", adminA, Map.of("itemId", comun, "activo", false))
                .status()).isEqualTo(200);
        assertThat(get("/api/catalogos/generos", adminA).ids()).doesNotContain(comun);
        assertThat(get("/api/catalogos/generos", adminB).ids()).contains(comun);

        assertThat(llamar("POST", "/api/empresa-catalogos/generos/aceptar-todos", adminA, null).status()).isEqualTo(200);
        assertThat(get("/api/catalogos/generos", adminA).ids()).contains(comun);
        assertThat(llamar("POST", "/api/empresa-catalogos/genero/rechazar-todos", adminA, null).status()).isEqualTo(200);
        assertThat(get("/api/catalogos/generos", adminA).ids()).isEmpty();
    }

    @Test
    void losCamposPropiosDeCadaCatalogoSeGuardan() throws Exception {
        String codigo = unico();
        Respuesta creado = llamar("POST", "/api/admin/catalogos/unidades-tarifa", adminA,
                Map.of("codigo", codigo, "nombre", "Quincena", "minutos", 21600));
        assertThat(creado.data().path("minutos").asInt()).isEqualTo(21600);
        assertThat(creado.data().path("activo").asBoolean()).isTrue();

        assertThat(llamar("POST", "/api/admin/catalogos/unidades-tarifa", adminA, Map.of("nombre", "Sin codigo")).error())
                .isEqualTo("ERR_MISSING_FIELDS");
        assertThat(get("/api/admin/catalogos/inventado", adminA).error()).isEqualTo("ERR_CATALOG_UNKNOWN");
    }

    @Test
    void unTipoNuevoSaleEnLaListaYNoPisaAOtro() throws Exception {
        get("/api/tipos-vehiculo", root);
        long primero = crear("/api/tipos-vehiculo", root, Map.of("nombre", "Primero", "activo", true));
        long segundo = crear("/api/tipos-vehiculo", root, Map.of("id", primero, "nombre", "Segundo", "activo", true));

        assertThat(segundo).isNotEqualTo(primero);
        assertThat(get("/api/tipos-vehiculo", root).ids()).contains(primero, segundo);
        assertThat(get("/api/tipos-vehiculo/" + primero, root).data().path("nombre").asString()).isEqualTo("Primero");

        assertThat(llamar("DELETE", "/api/tipos-vehiculo/" + segundo, root, null).status()).isEqualTo(204);
        assertThat(get("/api/tipos-vehiculo", root).ids()).doesNotContain(segundo);
        assertThat(llamar("POST", "/api/roles", adminA, Map.of("nombre", "ROL", "activo", true)).status()).isEqualTo(403);
    }

    @Test
    void unaEmpresaNuevaNaceConSuConfiguracionYSusCatalogos() throws Exception {
        assertThat(get("/api/catalogos/empresa/metodos-pago", adminA).data()).hasSize(10);
        assertThat(get("/api/catalogos/empresa/estados-ticket", adminA).data()).hasSize(4);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM empresa_config WHERE empresa_id = ?", Integer.class, a.empresa()))
                .isEqualTo(37);
    }

    private static Map<String, Object> genero() {
        return Map.of("codigo", unico(), "nombre", "Genero de prueba");
    }
}
