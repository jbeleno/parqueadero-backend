package com.usco.parqueaderos_api.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/** Da un id a cada petición, o acepta el que traiga, para seguirla en el log, la auditoría y la respuesta. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class IdPeticionFilter extends OncePerRequestFilter {

    public static final String CABECERA = "X-Request-Id";

    private static final Pattern ACEPTABLE = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String recibido = peticion.getHeader(CABECERA);
        String id = recibido != null && ACEPTABLE.matcher(recibido).matches() ? recibido : UUID.randomUUID().toString();
        respuesta.setHeader(CABECERA, id);
        try (MDC.MDCCloseable enElLog = MDC.putCloseable(PeticionHttp.ID, id)) {
            cadena.doFilter(peticion, respuesta);
        }
    }
}
