package com.usco.parqueaderos_api.common.storage;

import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.stream.Stream;

/** Imágenes en {@code app.images.dir}. En producción tiene que ser un volumen o se pierden en cada despliegue. */
@Slf4j
@Service
public class AlmacenImagenes {

    private static final String JPG = ".jpg", PNG = ".png";

    private final Path carpeta;

    public AlmacenImagenes(@Value("${app.images.dir:/app/images}") Path carpeta) {
        this.carpeta = carpeta;
    }

    @PostConstruct
    void crearCarpeta() {
        try {
            Files.createDirectories(carpeta);
        } catch (IOException e) {
            log.error("No se pudo crear la carpeta de imágenes {}", carpeta, e);
        }
    }

    /** Sustituye la que hubiera con esa clave y devuelve dónde quedó. */
    public String guardar(String clave, byte[] bytes, String contentType) {
        boolean esPng = "image/png".equals(contentType);
        Path destino = carpeta.resolve(clave + (esPng ? PNG : JPG));
        try {
            Files.createDirectories(destino.getParent());
            Path aMedias = Files.createTempFile(destino.getParent(), "subida", ".tmp");
            Files.write(aMedias, bytes);
            Files.move(aMedias, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            Files.deleteIfExists(carpeta.resolve(clave + (esPng ? JPG : PNG)));
            return destino.toString();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la imagen " + clave, e);
        }
    }

    /** La más reciente con esa clave: puede quedar una en cada formato. */
    public byte[] leer(String clave) {
        Path imagen = Stream.of(carpeta.resolve(clave + JPG), carpeta.resolve(clave + PNG)).filter(Files::exists)
                .max(Comparator.comparing(ruta -> ruta.toFile().lastModified()))
                .orElseThrow(() -> new ResourceNotFoundException("No hay imagen en " + clave));
        try {
            return Files.readAllBytes(imagen);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer la imagen " + clave, e);
        }
    }
}
