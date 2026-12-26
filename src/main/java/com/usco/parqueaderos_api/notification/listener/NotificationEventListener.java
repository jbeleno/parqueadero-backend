package com.usco.parqueaderos_api.notification.listener;

import com.usco.parqueaderos_api.notification.dto.NotificacionDTO;
import com.usco.parqueaderos_api.notification.service.NotificationService;
import com.usco.parqueaderos_api.notification.service.OcupacionNotificador;
import com.usco.parqueaderos_api.ocr.event.PlacaDetectadaEvent;
import com.usco.parqueaderos_api.parking.event.CamaraImagenActualizadaEvent;
import com.usco.parqueaderos_api.reservation.entity.Reserva;
import com.usco.parqueaderos_api.reservation.event.ReservaCanceladaEvent;
import com.usco.parqueaderos_api.reservation.event.ReservaCreadaEvent;
import com.usco.parqueaderos_api.reservation.repository.ReservaRepository;
import com.usco.parqueaderos_api.subscription.event.SuscripcionCanceladaEvent;
import com.usco.parqueaderos_api.ticket.event.TicketCerradoEvent;
import com.usco.parqueaderos_api.ticket.event.TicketCreadoEvent;
import com.usco.parqueaderos_api.ticket.event.TicketPuntoCambiadoEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

import static com.usco.parqueaderos_api.notification.service.OcupacionNotificador.LIBRE;
import static com.usco.parqueaderos_api.notification.service.OcupacionNotificador.OCUPADO;
import static com.usco.parqueaderos_api.notification.service.OcupacionNotificador.RESERVADO;

/** Convierte lo que pasa en tickets, reservas, cámaras y suscripciones en avisos por WebSocket. */
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;
    private final OcupacionNotificador ocupacion;
    private final ReservaRepository reservaRepository;

    @AlConfirmar
    public void onTicketCreado(TicketCreadoEvent event) {
        avisar(event.getParqueaderoId(), "TICKET_CREADO", "Nuevo ticket creado en el parqueadero", event.getTicketId(), null);
        ocupacion.puntoCambia(event.getParqueaderoId(), event.getPuntoParqueoId(), OCUPADO, event.getTicketId());
        ocupacion.cupoCambia(event.getParqueaderoId());
    }

    @AlConfirmar
    public void onTicketCerrado(TicketCerradoEvent event) {
        avisar(event.getParqueaderoId(), "TICKET_CERRADO", "Ticket cerrado — punto de parqueo liberado",
                event.getTicketId(), null);
        ocupacion.puntoCambia(event.getParqueaderoId(), event.getPuntoParqueoId(), LIBRE, event.getTicketId());
        ocupacion.cupoCambia(event.getParqueaderoId());
    }

    @AlConfirmar
    public void onTicketPuntoCambiado(TicketPuntoCambiadoEvent event) {
        ocupacion.puntoCambia(event.getParqueaderoId(), event.getPuntoParqueoAnteriorId(), LIBRE, event.getTicketId());
        ocupacion.puntoCambia(event.getParqueaderoId(), event.getPuntoParqueoNuevoId(), OCUPADO, event.getTicketId());
        Map<String, Object> data = new HashMap<>();
        data.put("ticketId", event.getTicketId());
        data.put("puntoParqueoAnteriorId", texto(event.getPuntoParqueoAnteriorId()));
        data.put("puntoParqueoNuevoId", texto(event.getPuntoParqueoNuevoId()));
        avisar(event.getParqueaderoId(), "TICKET_PUNTO_CAMBIADO", "Ticket movido a otro punto", event.getTicketId(), data);
        ocupacion.cupoCambia(event.getParqueaderoId());
    }

    @AlConfirmar
    public void onReservaCreada(ReservaCreadaEvent event) {
        notificationService.notificarUsuario(event.getUsuarioId(), NotificacionDTO.builder()
                .tipo("RESERVA_CREADA")
                .mensaje("Tu reserva fue creada exitosamente")
                .referenciaId(event.getReservaId())
                .parqueaderoId(event.getParqueaderoId())
                .build());
        reservaRepository.findById(event.getReservaId()).map(Reserva::getPuntoParqueo).ifPresent(punto ->
                ocupacion.puntoCambia(event.getParqueaderoId(), punto.getId(), RESERVADO, null));
        ocupacion.cupoCambia(event.getParqueaderoId());
    }

    @AlConfirmar
    public void onReservaCancelada(ReservaCanceladaEvent event) {
        ocupacion.puntoCambia(event.getParqueaderoId(), event.getPuntoParqueoId(), LIBRE, null);
        ocupacion.cupoCambia(event.getParqueaderoId());
    }

    @AlConfirmar
    public void onSuscripcionCancelada(SuscripcionCanceladaEvent event) {
        avisar(event.parqueaderoId(), "SPOT_STATUS_CHANGE",
                "Punto liberado: suscripcion #" + event.suscripcionId() + " cancelada", event.puntoParqueoId(),
                Map.of("puntoParqueoId", event.puntoParqueoId(), "suscripcionId", event.suscripcionId(),
                        "nuevoEstado", "DISPONIBLE", "nuevoEstadoLower", LIBRE));
    }

    @AlConfirmar
    public void onPlacaDetectada(PlacaDetectadaEvent event) {
        if (event.getParqueaderoId() == null || event.getPlaca() == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("cameraId", texto(event.getCamaraId()));
        data.put("tipoCamara", event.getTipoCamara());
        data.put("placa", event.getPlaca());
        data.put("confianza", event.getConfianza());
        data.put("detectedAt", texto(event.getDetectedAt()));
        data.put("accion", event.getAccion());
        data.put("ticketId", event.getTicketId());
        data.put("vehiculoId", event.getVehiculoId());
        data.put("vehiculoCreado", event.getVehiculoCreado());
        data.put("puntoParqueoId", event.getPuntoParqueoId());
        data.put("montoCalculado", event.getMontoCalculado());
        data.put("mensaje", event.getMensaje());
        avisar(event.getParqueaderoId(), "PLACA_DETECTADA",
                event.getMensaje() != null ? event.getMensaje() : "Placa detectada por camara", null, data);
    }

    @AlConfirmar
    public void onCamaraImagenActualizada(CamaraImagenActualizadaEvent event) {
        avisar(event.getParqueaderoId(), "CAMERA_IMAGE_UPDATED", null, null, Map.of(
                "cameraId", event.getCamaraId().toString(),
                "imagenUrl", "/api/camaras/" + event.getCamaraId() + "/imagen?t=" + event.getImagenTimestamp(),
                "timestamp", event.getImagenTimestamp().toString()));
    }

    private void avisar(Long parqueaderoId, String tipo, String mensaje, Long referenciaId, Object data) {
        notificationService.notificarParqueadero(parqueaderoId, NotificacionDTO.builder()
                .tipo(tipo)
                .mensaje(mensaje)
                .referenciaId(referenciaId)
                .parqueaderoId(parqueaderoId)
                .data(data)
                .build());
    }

    private static String texto(Object valor) {
        return valor == null ? null : valor.toString();
    }
}
