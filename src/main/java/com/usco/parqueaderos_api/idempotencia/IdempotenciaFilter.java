package com.usco.parqueaderos_api.idempotencia;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.idempotencia.PeticionesHechas.Hecha;
import com.usco.parqueaderos_api.common.web.PeticionHttp;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

/**
 * Con {@code Idempotency-Key}, repetir una petición devuelve la primera respuesta en vez de cobrar o dar entrada dos
 * veces. Solo se recuerda lo que salió bien: tras un error se puede reintentar con la misma clave.
 */
@Component
@Order(0)
@RequiredArgsConstructor
public class IdempotenciaFilter extends OncePerRequestFilter {

    public static final String CLAVE = "Idempotency-Key";
    public static final String REPETIDA = "Idempotent-Replayed";

    private static final Set<String> METODOS = Set.of("POST", "PUT", "PATCH");
    private static final int LARGO_MAXIMO = 255;

    private final PeticionesHechas hechas;
    private final ControlAcceso acceso;
    private final JsonMapper json;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        String tipo = peticion.getContentType();
        return peticion.getHeader(CLAVE) == null || !METODOS.contains(peticion.getMethod())
                || peticion.getRequestURI().startsWith("/api/auth/") || acceso.miUsuarioIdSiHay() == null
                || tipo != null && tipo.startsWith("multipart/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest original, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String clave = original.getHeader(CLAVE).trim();
        if (clave.isEmpty() || clave.length() > LARGO_MAXIMO) {
            PeticionHttp.rechazar(respuesta, json, HttpStatus.BAD_REQUEST,
                    CLAVE + " tiene que tener entre 1 y " + LARGO_MAXIMO + " caracteres", "ERR_INVALID_PARAM");
            return;
        }
        PeticionConCuerpo peticion = new PeticionConCuerpo(original);
        long usuarioId = acceso.miUsuarioId();
        String huella = peticion.huella();
        if (hechas.reservar(usuarioId, clave, huella)) {
            atender(peticion, respuesta, cadena, usuarioId, clave);
        } else {
            repetir(respuesta, huella, hechas.buscar(usuarioId, clave));
        }
    }

    private void atender(PeticionConCuerpo peticion, HttpServletResponse original, FilterChain cadena, long usuarioId,
                         String clave) throws ServletException, IOException {
        ContentCachingResponseWrapper respuesta = new ContentCachingResponseWrapper(original);
        try {
            cadena.doFilter(peticion, respuesta);
        } catch (ServletException | IOException | RuntimeException e) {
            hechas.soltar(usuarioId, clave);
            throw e;
        }
        if (HttpStatusCode.valueOf(respuesta.getStatus()).is2xxSuccessful()) {
            hechas.terminar(usuarioId, clave, respuesta.getStatus(), respuesta.getContentType(), respuesta.getContentAsByteArray());
        } else {
            hechas.soltar(usuarioId, clave);
        }
        respuesta.copyBodyToResponse();
    }

    private void repetir(HttpServletResponse respuesta, String huella, Optional<Hecha> anterior) throws IOException {
        if (anterior.isPresent() && !anterior.get().huella().equals(huella)) {
            PeticionHttp.rechazar(respuesta, json, HttpStatus.UNPROCESSABLE_CONTENT,
                    "Esa " + CLAVE + " ya se usó con otra petición", "ERR_IDEMPOTENCY_KEY_REUSED");
        } else if (anterior.isEmpty() || anterior.get().sinTerminar()) {
            PeticionHttp.rechazar(respuesta, json, HttpStatus.CONFLICT,
                    "La petición con esa " + CLAVE + " no ha terminado. Comprueba si se hizo antes de repetirla con otra clave.",
                    "ERR_IDEMPOTENCY_IN_PROGRESS");
        } else {
            Hecha hecha = anterior.get();
            respuesta.setStatus(hecha.estado());
            respuesta.setHeader(REPETIDA, "true");
            if (hecha.tipo() != null) respuesta.setContentType(hecha.tipo());
            respuesta.getOutputStream().write(hecha.respuesta());
        }
    }
}
