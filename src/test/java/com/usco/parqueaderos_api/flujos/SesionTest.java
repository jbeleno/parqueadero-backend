package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Value;

import java.util.Base64;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

class SesionTest extends ApiTestBase {

    @Value("${app.jwt.secret}") private String secreto;

    @Test
    void cincoClavesMalasBloqueanLaCuenta() throws Exception {
        Cuenta yo = cuenta(a.empresa());

        for (int i = 0; i < 5; i++) entrar(yo.correo(), "clave-equivocada");

        assertThat(entrar(yo.correo(), CLAVE).status()).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT bloqueado_hasta IS NOT NULL FROM usuario WHERE id = ?",
                Boolean.class, yo.id())).isTrue();
    }

    @Test
    void pasadoElBloqueoSeCuentaDesdeCero() throws Exception {
        Cuenta yo = bloqueada();
        jdbc.update("UPDATE usuario SET bloqueado_hasta = bloqueado_hasta - interval '31 minutes' WHERE id = ?", yo.id());

        assertThat(entrar(yo.correo(), "clave-equivocada").status()).isEqualTo(401);
        assertThat(entrar(yo.correo(), CLAVE).status()).isEqualTo(200);
    }

    @Test
    void recuperarLaClaveDesbloqueaLaCuenta() throws Exception {
        Cuenta yo = bloqueada();

        assertThat(llamar("POST", "/api/auth/resetear-password", null, Map.of("correo", yo.correo(),
                "pin", pinDeRecuperacion(yo), "passwordNuevo", "otra-clave-larga")).status()).isEqualTo(200);
        assertThat(entrar(yo.correo(), "otra-clave-larga").status()).isEqualTo(200);
    }

    @Test
    void elCorreoNoDistingueMayusculas() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        String mayusculas = yo.correo().toUpperCase();

        assertThat(entrar(mayusculas, CLAVE).status()).isEqualTo(200);
        assertThat(llamar("POST", "/api/auth/olvide-password", null, Map.of("correo", mayusculas)).status()).isEqualTo(200);
        verify(emailService).enviarRecuperacionPassword(eq(yo.correo()), any(), any());
        assertThat(llamar("POST", "/api/auth/registro", null, Map.of("nombre", "X", "apellido", "X", "tipoDocumento", "CC",
                "numeroDocumento", unico(), "correo", mayusculas, "password", CLAVE)).status()).isEqualTo(422);
    }

    @Test
    void dosCuentasViejasConElMismoCorreoEntranCadaUnaEnLaSuya() throws Exception {
        Cuenta una = cuenta(a.empresa());
        Cuenta otra = cuenta(b.empresa());
        String mayusculas = una.correo().toUpperCase();
        jdbc.update("UPDATE usuario SET correo = ? WHERE id = ?", mayusculas, otra.id());

        assertThat(entrar(una.correo(), CLAVE).data().path("empresaId").asLong()).isEqualTo(a.empresa());
        assertThat(entrar(mayusculas, CLAVE).data().path("empresaId").asLong()).isEqualTo(b.empresa());
    }

    @Test
    void seSaleTambienConElTokenDeAccesoVencido() throws Exception {
        Map<String, String> sesion = Map.of("refreshToken",
                entrar(root.correo(), CLAVE).data().path("refreshToken").asString());

        String vencido = Jwts.builder().subject(root.correo()).issuedAt(new Date(0)).expiration(new Date(1000))
                .signWith(Keys.hmacShaKeyFor(Base64.getDecoder().decode(secreto))).compact();
        assertThat(get("/api/auth/me", conToken(vencido)).status()).isEqualTo(403);

        assertThat(llamar("POST", "/api/auth/logout", conToken(vencido), sesion).status()).isEqualTo(200);
        assertThat(llamar("POST", "/api/auth/refresh", null, sesion).status()).isEqualTo(422);
    }

    @Test
    void unPinSeQuemaAlQuintoIntento() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        String pin = pinDeRecuperacion(yo);
        String equivocado = pin.equals("111111") ? "222222" : "111111";

        for (int i = 0; i < 5; i++) {
            assertThat(llamar("POST", "/api/auth/verificar-pin", null,
                    Map.of("correo", yo.correo(), "pin", equivocado)).status()).isEqualTo(422);
        }

        assertThat(llamar("POST", "/api/auth/resetear-password", null, Map.of("correo", yo.correo(), "pin", pin,
                "passwordNuevo", "otra-clave-larga")).status()).isEqualTo(422);
        assertThat(entrar(yo.correo(), CLAVE).status()).isEqualTo(200);
    }

    @Test
    void unPinBuenoSigueSirviendoTrasUnFallo() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        String pin = pinDeRecuperacion(yo);
        llamar("POST", "/api/auth/verificar-pin", null, Map.of("correo", yo.correo(),
                "pin", pin.equals("111111") ? "222222" : "111111"));

        assertThat(llamar("POST", "/api/auth/verificar-pin", null,
                Map.of("correo", yo.correo(), "pin", pin)).status()).isEqualTo(200);
        assertThat(llamar("POST", "/api/auth/resetear-password", null, Map.of("correo", yo.correo(), "pin", pin,
                "passwordNuevo", "otra-clave-larga")).status()).isEqualTo(200);
        assertThat(entrar(yo.correo(), "otra-clave-larga").status()).isEqualTo(200);
    }

    @Test
    void unaCuentaInactivaNoEntraNiSigueDentro() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        String refresco = entrar(yo.correo(), CLAVE).data().path("refreshToken").asString();

        assertThat(llamar("PUT", "/api/admin/usuarios/" + yo.id() + "/estado?estadoId=2", root, null).status())
                .isEqualTo(200);

        assertThat(entrar(yo.correo(), CLAVE).status()).isNotEqualTo(200);
        assertThat(get("/api/auth/me", yo).status()).isIn(401, 403);
        assertThat(llamar("POST", "/api/auth/refresh", null, Map.of("refreshToken", refresco)).status())
                .isNotEqualTo(200);

        llamar("PUT", "/api/admin/usuarios/" + yo.id() + "/estado?estadoId=1", root, null);
        assertThat(entrar(yo.correo(), CLAVE).status()).isEqualTo(200);
    }

    @Test
    void elTokenDeUnaCuentaQueYaNoExisteNoRompeLaPeticion() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        jdbc.update("UPDATE usuario SET correo = ? WHERE id = ?", unico() + "@local.test", yo.id());

        assertThat(get("/api/auth/me", yo).status()).isIn(401, 403);
    }

    private Cuenta conToken(String token) {
        return new Cuenta(root.id(), root.personaId(), root.correo(), token);
    }

    private Cuenta bloqueada() throws Exception {
        Cuenta cuenta = cuenta(a.empresa());
        for (int i = 0; i < 5; i++) entrar(cuenta.correo(), "clave-equivocada");
        assertThat(entrar(cuenta.correo(), CLAVE).status()).isEqualTo(422);
        return cuenta;
    }

    private Respuesta entrar(String correo, String clave) throws Exception {
        return llamar("POST", "/api/auth/login", null, Map.of("correo", correo, "password", clave));
    }

    private String pinDeRecuperacion(Cuenta de) throws Exception {
        llamar("POST", "/api/auth/olvide-password", null, Map.of("correo", de.correo()));
        ArgumentCaptor<String> pin = ArgumentCaptor.forClass(String.class);
        verify(emailService).enviarRecuperacionPassword(eq(de.correo()), any(), pin.capture());
        return pin.getValue();
    }

    @Test
    void cambiarLaClaveCierraLoQueEstabaAbierto() throws Exception {
        Cuenta cuenta = cuenta(a.empresa());
        jdbc.update("UPDATE usuario SET clave_cambiada_en = now() - interval '1 hour' WHERE id = ?", cuenta.id());
        assertThat(get("/api/auth/me", cuenta).status()).isEqualTo(200);

        jdbc.update("UPDATE usuario SET clave_cambiada_en = now() + interval '2 seconds' WHERE id = ?", cuenta.id());
        assertThat(get("/api/auth/me", cuenta).status()).isEqualTo(403);

        assertThat(llamar("PUT", "/api/usuarios/" + cuenta.id(), root, Map.of("correo", cuenta.correo(),
                "personaId", cuenta.personaId(), "estadoId", 1, "password", "otra-clave-larga")).status()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT clave_cambiada_en <= now() FROM usuario WHERE id = ?", Boolean.class, cuenta.id()))
                .isTrue();
        Respuesta login = llamar("POST", "/api/auth/login", null, Map.of("correo", cuenta.correo(), "password", "otra-clave-larga"));
        assertThat(get("/api/auth/me", new Cuenta(cuenta.id(), cuenta.personaId(), cuenta.correo(),
                login.data().path("accessToken").asString())).status()).as("en el mismo segundo").isEqualTo(200);
    }

    @Test
    void elTokenNoPasaAQuienSeQuedeConElCorreo() throws Exception {
        Cuenta antes = cuenta(a.empresa());
        Cuenta despues = cuenta(b.empresa(), ADMIN);
        jdbc.update("UPDATE usuario SET correo = 'libre-' || correo WHERE id = ?", antes.id());
        jdbc.update("UPDATE usuario SET correo = ? WHERE id = ?", antes.correo(), despues.id());

        assertThat(get("/api/auth/me", antes).status()).isEqualTo(403);
    }

    @Test
    void unaClaveQueNoCabeEnBcryptSeRechaza() throws Exception {
        String larga = "ñ".repeat(40);
        assertThat(llamar("POST", "/api/auth/registro", null, Map.of("nombre", "X", "apellido", "X", "tipoDocumento", "CC",
                "numeroDocumento", unico(), "correo", unico().toLowerCase() + "@local.test", "password", larga)).error())
                .isEqualTo("ERR_VALIDATION");
    }

}
