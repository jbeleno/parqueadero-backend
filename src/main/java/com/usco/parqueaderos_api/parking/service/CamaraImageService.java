package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.storage.ImageStorageService;
import com.usco.parqueaderos_api.parking.entity.Camara;
import com.usco.parqueaderos_api.parking.event.CamaraImagenActualizadaEvent;
import com.usco.parqueaderos_api.parking.repository.CamaraRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** La última foto de cada cámara. Subirla avisa por evento, que es lo que dispara la lectura de placas. */
@Slf4j
@Service
@RequiredArgsConstructor
public class CamaraImageService {

    private final CamaraRepository camaraRepo;
    private final ImageStorageService imageStorage;
    private final ControlAcceso acceso;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Camara uploadImagen(Long camaraId, MultipartFile archivo) {
        acceso.exigirAdministrador();
        ImagenDeCamara imagen = ImagenDeCamara.desde(archivo);
        Camara camara = porId(camaraRepo, "Camara", camaraId);
        acceso.exigirGestion(camara.parqueadero());

        LocalDateTime ahora = LocalDateTime.now();
        camara.setImagenPath(imageStorage.save(clave(camara), imagen.bytes(), imagen.contentType()));
        camara.setImagenTimestamp(ahora);
        camara.setImagenContentType(imagen.contentType());
        eventPublisher.publishEvent(new CamaraImagenActualizadaEvent(
                this, camaraId, camara.parqueadero().getId(), ahora));
        log.info("Imagen actualizada para camara {} ({} bytes, {})", camaraId, imagen.bytes().length, imagen.contentType());
        return camara;
    }

    @Transactional(readOnly = true)
    public ImagenData getImagen(Long camaraId) {
        Camara camara = porId(camaraRepo, "Camara", camaraId);
        acceso.exigirLectura(camara.parqueadero());
        if (camara.getImagenPath() == null) {
            throw new ResourceNotFoundException("Imagen de camara", camaraId);
        }
        return new ImagenData(imageStorage.read(clave(camara)), camara.getImagenContentType(), camara.getImagenTimestamp());
    }

    private static String clave(Camara camara) {
        return "camaras/" + camara.getId();
    }

    public record ImagenData(byte[] bytes, String contentType, LocalDateTime timestamp) {}
}
