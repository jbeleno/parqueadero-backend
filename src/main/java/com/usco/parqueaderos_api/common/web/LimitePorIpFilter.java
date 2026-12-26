package com.usco.parqueaderos_api.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tope por minuto y dirección en las rutas que prueban credenciales o mandan correos. El bloqueo por cuenta no frena a
 * quien prueba una clave en muchas cuentas. La cuenta vive en memoria: vale con una sola instancia de la API.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class LimitePorIpFilter extends OncePerRequestFilter {

    public static final Set<String> RUTAS = Set.of("/api/auth/login", "/api/auth/registro", "/api/auth/confirmar-cuenta",
            "/api/auth/reenviar-confirmacion", "/api/auth/olvide-password", "/api/auth/verificar-pin",
            "/api/auth/resetear-password");

    private record Minuto(long numero, Map<String, Integer> porIp) {}

    private final int maximo;
    private final Clock reloj;
    private final JsonMapper json;
    private volatile Minuto actual = new Minuto(0, Map.of());

    @Autowired
    public LimitePorIpFilter(@Value("${app.security.intentos-por-minuto-ip}") int maximo, JsonMapper json) {
        this(maximo, Clock.systemUTC(), json);
    }

    LimitePorIpFilter(int maximo, Clock reloj, JsonMapper json) {
        this.maximo = maximo;
        this.reloj = reloj;
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        return !"POST".equals(peticion.getMethod())
                || !RUTAS.contains(UriUtils.decode(peticion.getRequestURI(), StandardCharsets.UTF_8));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        long segundos = reloj.instant().getEpochSecond();
        if (minuto(segundos / 60).porIp().merge(PeticionHttp.ip(peticion), 1, Integer::sum) <= maximo) {
            cadena.doFilter(peticion, respuesta);
            return;
        }
        respuesta.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(60 - segundos % 60));
        PeticionHttp.rechazar(respuesta, json, HttpStatus.TOO_MANY_REQUESTS,
                "Demasiados intentos seguidos. Espera un minuto.", "ERR_TOO_MANY_REQUESTS");
    }

    private synchronized Minuto minuto(long numero) {
        if (actual.numero() != numero) actual = new Minuto(numero, new ConcurrentHashMap<>());
        return actual;
    }
}
