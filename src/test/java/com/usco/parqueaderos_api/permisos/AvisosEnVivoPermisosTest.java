package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.auth.service.AutenticadorJwt;
import com.usco.parqueaderos_api.notification.config.GuardiaStomp;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;

import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AvisosEnVivoPermisosTest extends ApiTestBase {

    @Autowired private GuardiaStomp porDefecto;
    @Autowired private AutenticadorJwt autenticador;
    @Autowired private ControlAcceso acceso;
    @Autowired private ParqueaderoRepository parqueaderos;

    @Test
    void porDefectoSePuedeEscucharSinSesionPeroNoPublicar() {
        assertThat(conectar(porDefecto, null)).isNull();
        suscribir(porDefecto, null, "/topic/parqueadero/" + a.parqueadero());

        assertThatThrownBy(() -> tramitar(porDefecto, StompCommand.SEND, null, "/topic/parqueadero/" + a.parqueadero(), null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void conLaSesionExigidaCadaUnoEscuchaLoSuyo() throws Exception {
        GuardiaStomp guardia = new GuardiaStomp(autenticador, acceso, parqueaderos, true);
        Cuenta operario = personal(a, OPERARIO_CAJA);
        Principal sesion = conectar(guardia, operario);
        assertThat(sesion.getName()).isEqualTo(operario.correo());

        suscribir(guardia, sesion, "/topic/parqueadero/" + a.parqueadero());
        suscribir(guardia, sesion, "/queue/usuario/" + operario.id());

        assertThatThrownBy(() -> conectar(guardia, null)).isInstanceOf(AccessDeniedException.class);
        for (String ajeno : new String[]{"/topic/parqueadero/" + b.parqueadero(), "/topic/parqueadero/*",
                "/topic/**", "/queue/usuario/" + root.id()}) {
            assertThatThrownBy(() -> suscribir(guardia, sesion, ajeno)).as(ajeno).isInstanceOf(AccessDeniedException.class);
        }
        Principal cliente = conectar(guardia, cuenta(a.empresa()));
        assertThatThrownBy(() -> suscribir(guardia, cliente, "/topic/parqueadero/" + a.parqueadero()))
                .isInstanceOf(AccessDeniedException.class);
    }

    private static Principal conectar(GuardiaStomp guardia, Cuenta quien) {
        return tramitar(guardia, StompCommand.CONNECT, null, null, quien == null ? null : "Bearer " + quien.token());
    }

    private static void suscribir(GuardiaStomp guardia, Principal sesion, String destino) {
        tramitar(guardia, StompCommand.SUBSCRIBE, sesion, destino, null);
    }

    private static Principal tramitar(GuardiaStomp guardia, StompCommand comando, Principal sesion, String destino, String cabecera) {
        StompHeaderAccessor trama = StompHeaderAccessor.create(comando);
        trama.setLeaveMutable(true);
        trama.setUser(sesion);
        if (destino != null) trama.setDestination(destino);
        if (cabecera != null) trama.setNativeHeader("Authorization", cabecera);
        guardia.preSend(MessageBuilder.createMessage(new byte[0], trama.getMessageHeaders()), null);
        return trama.getUser();
    }
}
