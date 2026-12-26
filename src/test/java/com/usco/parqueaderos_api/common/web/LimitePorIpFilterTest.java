package com.usco.parqueaderos_api.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LimitePorIpFilterTest {

    private final Reloj reloj = new Reloj();
    private final LimitePorIpFilter filtro = new LimitePorIpFilter(2, reloj, JsonMapper.shared());

    @Test
    void elTerceroDelMinutoSeRechazaYAlSiguienteVuelveAPasar() throws Exception {
        assertThat(entrar("10.0.0.1", "/api/auth/login").getStatus()).isEqualTo(200);
        assertThat(entrar("10.0.0.1", "/api/auth/logi%6E").getStatus()).isEqualTo(200);

        MockHttpServletResponse tercero = entrar("10.0.0.1", "/api/auth/login");
        assertThat(tercero.getStatus()).isEqualTo(429);
        assertThat(tercero.getHeader("Retry-After")).isEqualTo("60");
        assertThat(tercero.getContentAsString()).contains("ERR_TOO_MANY_REQUESTS");
        assertThat(entrar("10.0.0.2", "/api/auth/login").getStatus()).isEqualTo(200);
        assertThat(entrar("10.0.0.1", "/api/auth/refresh").getStatus()).isEqualTo(200);

        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(1));
        assertThat(entrar("10.0.0.1", "/api/auth/login").getStatus()).isEqualTo(200);
    }

    private MockHttpServletResponse entrar(String ip, String ruta) throws Exception {
        MockHttpServletRequest peticion = new MockHttpServletRequest("POST", ruta);
        peticion.addHeader("X-Forwarded-For", ip + ", 172.18.0.2");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(peticion, respuesta, new MockFilterChain());
        return respuesta;
    }

    private static class Reloj extends Clock {
        private Instant ahora = Instant.parse("2026-01-01T00:00:00Z");

        @Override public Instant instant() { return ahora; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return this; }
    }
}
