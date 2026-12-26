package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorreoTest extends ApiTestBase {

    @Autowired private JavaMailSenderImpl configurado;
    @Autowired private HealthEndpoint salud;

    @Test
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void unServidorQueNoContestaNoDejaLaPeticionColgada() throws Exception {
        try (ServerSocket mudo = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            JavaMailSenderImpl correo = new JavaMailSenderImpl();
            correo.setHost(mudo.getInetAddress().getHostAddress());
            correo.setPort(mudo.getLocalPort());
            correo.setUsername("tests");
            correo.setPassword("cualquiera");
            correo.setJavaMailProperties(configurado.getJavaMailProperties());
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom("tests@localhost");
            mensaje.setTo("nadie@localhost");

            assertThatThrownBy(() -> correo.send(mensaje)).isInstanceOf(MailException.class)
                    .hasRootCauseInstanceOf(SocketTimeoutException.class);
        }
    }

    @Test
    void laSaludNoDependeDelCorreo() {
        assertThat(salud.healthForPath("mail")).isNull();
        assertThat(salud.health().getStatus().getCode()).isEqualTo("UP");
    }
}
