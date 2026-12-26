package com.usco.parqueaderos_api.common.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    /** Síncrono: si no sale, el registro se deshace, porque sin PIN la cuenta no sirve. */
    public void enviarConfirmacionCuenta(String correo, String nombre, String pin) {
        enviar(correo, "Confirma tu cuenta - Parqueaderos", PlantillasCorreo.confirmacion(nombre, pin));
    }

    public void enviarRecuperacionPassword(String correo, String nombre, String pin) {
        enviar(correo, "Codigo de recuperacion - Parqueaderos", PlantillasCorreo.recuperacion(nombre, pin));
    }

    /** Solo informa: si falla, la contraseña ya quedó cambiada. */
    @Async
    public void enviarCambioPasswordExitoso(String correo, String nombre) {
        enviar(correo, "Contrasena actualizada - Parqueaderos",
                PlantillasCorreo.contrasenaCambiada(nombre, LocalDateTime.now()));
    }

    private void enviar(String para, String asunto, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(para);
            helper.setSubject(asunto);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Email enviado a {} - {}", para, asunto);
        } catch (MessagingException | MailException e) {
            log.error("CRITICO: fallo envio de email a {} ({}): {}", para, asunto, e.getMessage(), e);
            throw new BusinessException(
                    "No se pudo enviar el correo. Intenta de nuevo en unos minutos.",
                    "ERR_EMAIL_DELIVERY");
        }
    }
}
