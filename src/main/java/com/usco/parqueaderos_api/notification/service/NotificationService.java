package com.usco.parqueaderos_api.notification.service;

import com.usco.parqueaderos_api.notification.dto.NotificacionDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    /** A quien esté escuchando {@code /topic/parqueadero/{id}}. */
    public void notificarParqueadero(Long parqueaderoId, NotificacionDTO notificacion) {
        String destino = "/topic/parqueadero/" + parqueaderoId;
        messagingTemplate.convertAndSend(destino, notificacion);
        log.info("Notificación enviada a {}: {} - id={}", destino, notificacion.getTipo(), notificacion.getReferenciaId());
    }

    /** A la cola de una persona: {@code /queue/usuario/{id}}. */
    public void notificarUsuario(Long usuarioId, NotificacionDTO notificacion) {
        String destino = "/queue/usuario/" + usuarioId;
        messagingTemplate.convertAndSend(destino, notificacion);
        log.info("Notificación enviada a {}: {} - id={}", destino, notificacion.getTipo(), notificacion.getReferenciaId());
    }
}
