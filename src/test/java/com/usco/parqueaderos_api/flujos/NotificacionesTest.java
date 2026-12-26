package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.notification.service.NotificationService;
import com.usco.parqueaderos_api.soporte.ApiTestBase;
import com.usco.parqueaderos_api.ticket.event.TicketCreadoEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

class NotificacionesTest extends ApiTestBase {

    @Autowired private ApplicationEventPublisher eventos;
    @Autowired private TransactionTemplate transaccion;
    @MockitoBean private NotificationService notificaciones;

    @Test
    void elAvisoSaleCuandoElCambioYaEstaGuardado() {
        TicketCreadoEvent evento = new TicketCreadoEvent(this, 1L, a.parqueadero(), a.punto());

        transaccion.executeWithoutResult(estado -> {
            eventos.publishEvent(evento);
            verify(notificaciones, after(500).never()).notificarParqueadero(any(), any());
        });

        verify(notificaciones, timeout(5000)).notificarParqueadero(eq(a.parqueadero()),
                argThat(aviso -> "OCUPACION_ACTUALIZADA".equals(aviso.getTipo())));
    }

    @Test
    void siElCambioSeDeshaceNoHayAviso() {
        transaccion.executeWithoutResult(estado -> {
            eventos.publishEvent(new TicketCreadoEvent(this, 1L, a.parqueadero(), a.punto()));
            estado.setRollbackOnly();
        });

        verify(notificaciones, after(500).never()).notificarParqueadero(any(), any());
    }
}
