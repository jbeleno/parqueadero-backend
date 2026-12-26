package com.usco.parqueaderos_api.common.web;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Lo que los filtros comparten sobre la petición en curso. */
public final class PeticionHttp {

    static final String ID = "peticionId";

    private PeticionHttp() {}

    /** El mismo id que sale en la cabecera {@code X-Request-Id} y en cada línea del log. */
    public static String id() {
        return MDC.get(ID);
    }

    /** La primera dirección de {@code X-Forwarded-For}, que pone el proxy; sin proxy, la de la conexión. */
    public static String ip(HttpServletRequest peticion) {
        String reenviada = peticion.getHeader("X-Forwarded-For");
        return reenviada == null || reenviada.isBlank() ? peticion.getRemoteAddr() : reenviada.split(",")[0].trim();
    }

    /** Un error con la forma de siempre desde un filtro, donde no llega el manejador de excepciones. */
    public static void rechazar(HttpServletResponse respuesta, JsonMapper json, HttpStatus estado, String mensaje, String codigo)
            throws IOException {
        respuesta.setStatus(estado.value());
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        respuesta.getWriter().write(json.writeValueAsString(ApiResponse.error(mensaje, codigo)));
    }
}
