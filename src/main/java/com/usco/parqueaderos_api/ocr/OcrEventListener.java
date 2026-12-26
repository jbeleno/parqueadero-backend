package com.usco.parqueaderos_api.ocr;

import com.usco.parqueaderos_api.common.storage.ImageStorageService;
import com.usco.parqueaderos_api.ocr.event.PlacaDetectadaEvent;
import com.usco.parqueaderos_api.parking.entity.Camara;
import com.usco.parqueaderos_api.parking.entity.TipoCamara;
import com.usco.parqueaderos_api.parking.event.CamaraImagenActualizadaEvent;
import com.usco.parqueaderos_api.parking.repository.CamaraRepository;
import com.usco.parqueaderos_api.ticket.service.PlacaDetectadaService;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;

/**
 * Lee las placas de cada imagen nueva de una cámara y actúa con ellas. Va aparte de la petición que subió la imagen:
 * el resultado llega por el aviso en vivo.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OcrEventListener {

    private final PlateReaderClient lector;
    private final CamaraRepository camaraRepository;
    private final ImageStorageService imagenes;
    private final PlacaDetectadaService placas;
    private final ApplicationEventPublisher eventos;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onImagenActualizada(CamaraImagenActualizadaEvent event) {
        camaraRepository.findById(event.getCamaraId())
                .filter(camara -> camara.getImagenPath() != null)
                .ifPresent(camara -> leer(camara, event.getParqueaderoId()));
    }

    private void leer(Camara camara, Long parqueaderoId) {
        byte[] imagen;
        try {
            imagen = imagenes.read("camaras/" + camara.getId());
        } catch (RuntimeException e) {
            log.warn("OCR: no se pudo leer la imagen de la camara {}", camara.getId(), e);
            return;
        }
        LocalDateTime cuando = LocalDateTime.now();
        TipoCamara tipo = camara.getTipo() == null ? TipoCamara.SEGURIDAD : camara.getTipo();
        for (var leida : lector.readPlates(camara.getId(), imagen, camara.getImagenContentType())) {
            ResultadoCamara resultado = placas.procesar(parqueaderoId, tipo, leida.placa());
            log.info("OCR: camara={} tipo={} placa={} confianza={} accion={} ticket={}", camara.getId(), tipo,
                    leida.placa(), leida.confianza(), resultado.accion(), resultado.ticketId());
            eventos.publishEvent(new PlacaDetectadaEvent(this, camara.getId(), parqueaderoId, tipo.name(), leida.placa(),
                    leida.confianza(), cuando, resultado.accion().name(), resultado.ticketId(), resultado.vehiculoId(),
                    resultado.vehiculoCreado(), resultado.puntoParqueoId(), resultado.montoCalculado(), resultado.mensaje()));
        }
    }
}
