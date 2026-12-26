package com.usco.parqueaderos_api.subscription.service;

import com.usco.parqueaderos_api.notification.dto.NotificacionDTO;
import com.usco.parqueaderos_api.notification.service.NotificationService;
import com.usco.parqueaderos_api.subscription.entity.Suscripcion;
import com.usco.parqueaderos_api.subscription.repository.SuscripcionRepository;
import com.usco.parqueaderos_api.user.entity.Persona;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Avisa cada mañana, al parqueadero y a la persona dueña, de lo que está por vencer. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SuscripcionAvisoVencimientoJob {

    private final SuscripcionRepository suscripcionRepo;
    private final UsuarioRepository usuarioRepo;
    private final NotificationService notificationService;

    @Value("${app.suscripcion.aviso-dias:3}")
    private int avisoDias;

    @Scheduled(cron = "${app.suscripcion.aviso-cron:0 0 9 * * *}")
    @Transactional(readOnly = true)
    public void notificarProximasAVencer() {
        LocalDateTime ahora = LocalDateTime.now();
        List<Suscripcion> proximas = suscripcionRepo.findProximasAVencer(ahora, ahora.plusDays(avisoDias), null);
        log.info("{} suscripciones por vencer en {} dias", proximas.size(), avisoDias);
        proximas.forEach(suscripcion -> avisar(suscripcion, Duration.between(ahora, suscripcion.getFechaFin()).toDays()));
    }

    private void avisar(Suscripcion suscripcion, long diasRestantes) {
        String placa = suscripcion.getVehiculo().getPlaca();
        Long parqueaderoId = suscripcion.getParqueadero().getId();
        Map<String, Object> data = new HashMap<>();
        data.put("suscripcionId", suscripcion.getId());
        data.put("tipo", suscripcion.getTipo().name());
        data.put("placa", placa);
        data.put("fechaFin", suscripcion.getFechaFin().toString());
        data.put("diasRestantes", diasRestantes);
        NotificacionDTO aviso = NotificacionDTO.builder()
                .tipo("SUSCRIPCION_PROXIMA_A_VENCER")
                .mensaje(placa + " vence en " + diasRestantes + " dia(s)")
                .referenciaId(suscripcion.getId())
                .parqueaderoId(parqueaderoId)
                .data(data)
                .build();
        notificationService.notificarParqueadero(parqueaderoId, aviso);

        Persona duena = suscripcion.getVehiculo().getPersona();
        if (duena != null) {
            usuarioRepo.findIdsByPersonaId(duena.getId()).forEach(id -> notificationService.notificarUsuario(id, aviso));
        }
    }
}
