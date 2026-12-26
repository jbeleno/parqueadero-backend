package com.usco.parqueaderos_api.audit.aspect;

import com.usco.parqueaderos_api.audit.context.AuditContextFilter;
import com.usco.parqueaderos_api.common.validation.Motivo;
import com.usco.parqueaderos_api.common.web.PeticionHttp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;
import java.util.regex.Pattern;

/** Todo cambio que hace una persona lleva su porqué en la cabecera {@code X-Motivo-Operacion}: queda en la auditoría. */
@Component
@RequiredArgsConstructor
public class MotivoObligatorioInterceptor implements HandlerInterceptor {

    private static final Set<String> LECTURA = Set.of("GET", "HEAD", "OPTIONS");

    /** Lo que hace el cliente por su cuenta, lo que sube el lector de placas y lo que no cambia nada. */
    private static final Pattern SIN_MOTIVO = Pattern.compile(
            "/api/auth/.*|/api/personas.*|/api/usuarios|/api/camaras/[^/]+/imagen|/api/reportes-parametrizables/[^/]+/ejecutar");

    private final JsonMapper json;

    public static boolean exige(String metodo, String ruta) {
        return !LECTURA.contains(metodo) && !SIN_MOTIVO.matcher(ruta).matches()
                && !("POST".equals(metodo) && ruta.startsWith("/api/vehiculos"));
    }

    @Override
    public boolean preHandle(HttpServletRequest peticion, HttpServletResponse respuesta, Object destino) throws Exception {
        if (!(destino instanceof HandlerMethod) || !exige(peticion.getMethod(), peticion.getRequestURI())) return true;
        String motivo = peticion.getHeader(AuditContextFilter.HEADER_MOTIVO);
        if (motivo != null && motivo.trim().length() >= Motivo.MINIMO) return true;

        PeticionHttp.rechazar(respuesta, json, HttpStatus.BAD_REQUEST,
                "Header X-Motivo-Operacion es obligatorio (min " + Motivo.MINIMO + " caracteres) para toda operacion modificadora",
                "ERR_MOTIVO_OBLIGATORIO");
        return false;
    }
}
