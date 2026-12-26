package com.usco.parqueaderos_api.notification.config;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.auth.service.AutenticadorJwt;
import com.usco.parqueaderos_api.common.util.Buscar;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.stereotype.Component;

/**
 * Los avisos solo salen del servidor. Con {@code app.ws.exigir-sesion}, además, conectarse pide el mismo JWT que la
 * API y cada quien se suscribe a los parqueaderos que gestiona y a su propia cola.
 */
@Component
public class GuardiaStomp implements ChannelInterceptor {

    private static final String PARQUEADERO = "/topic/parqueadero/";
    private static final String USUARIO = "/queue/usuario/";

    private final AutenticadorJwt autenticador;
    private final ControlAcceso acceso;
    private final ParqueaderoRepository parqueaderos;
    private final boolean exigirSesion;

    public GuardiaStomp(AutenticadorJwt autenticador, ControlAcceso acceso, ParqueaderoRepository parqueaderos,
                        @Value("${app.ws.exigir-sesion}") boolean exigirSesion) {
        this.autenticador = autenticador;
        this.acceso = acceso;
        this.parqueaderos = parqueaderos;
        this.exigirSesion = exigirSesion;
    }

    @Override
    public Message<?> preSend(Message<?> mensaje, MessageChannel canal) {
        StompHeaderAccessor trama = MessageHeaderAccessor.getAccessor(mensaje, StompHeaderAccessor.class);
        if (trama == null || trama.getCommand() == null) return mensaje;
        switch (trama.getCommand()) {
            case SEND -> throw new AccessDeniedException("Este canal solo recibe avisos");
            case CONNECT, STOMP -> {
                if (exigirSesion) trama.setUser(autenticador.autenticar(trama.getFirstNativeHeader("Authorization"))
                        .orElseThrow(() -> new AccessDeniedException("Falta una sesión válida")));
            }
            case SUBSCRIBE -> {
                if (exigirSesion) autorizar((Authentication) trama.getUser(), String.valueOf(trama.getDestination()));
            }
            default -> { }
        }
        return mensaje;
    }

    private void autorizar(Authentication sesion, String destino) {
        if (sesion == null) throw new AccessDeniedException("Falta una sesión válida");
        SecurityContextHolder.setContext(new SecurityContextImpl(sesion));
        try {
            if (destino.matches(PARQUEADERO + "\\d{1,18}")) {
                acceso.exigirGestion(Buscar.porId(parqueaderos, "Parqueadero",
                        Long.valueOf(destino.substring(PARQUEADERO.length()))));
            } else if (!destino.equals(USUARIO + acceso.miUsuarioId())) {
                throw new AccessDeniedException("Destino fuera de tu alcance");
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
