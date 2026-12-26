package com.usco.parqueaderos_api.parking.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.parking.entity.Camara;
import com.usco.parqueaderos_api.parking.service.CamaraImageService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.Map;

@Tag(name = "Dispositivos")
@RestController
@RequestMapping("/api/camaras")
@RequiredArgsConstructor
public class CamaraImageController {

    private final CamaraImageService camaraImageService;

    /** Cambia la imagen de una cámara por un JPG o PNG de hasta 5 MB. Se guarda reducida a 1280×720 como mucho. */
    @PostMapping(value = "/{id}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<Map<String, Object>> uploadImagen(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        Camara saved = camaraImageService.uploadImagen(id, file);
        Map<String, Object> data = Map.of(
                "cameraId", saved.getId().toString(),
                "imagenUrl", "/api/camaras/" + saved.getId() + "/imagen?t="
                        + (saved.getImagenTimestamp() != null
                            ? saved.getImagenTimestamp().toString() : ""),
                "imagenTimestamp", saved.getImagenTimestamp()
        );
        return ApiResponse.ok(data, "Imagen actualizada");
    }

    /** La última imagen de una cámara. */
    @GetMapping("/{id}/imagen")
    public ResponseEntity<byte[]> getImagen(@PathVariable Long id) {
        CamaraImageService.ImagenData img = camaraImageService.getImagen(id);
        return ResponseEntity.ok()
                .contentType(img.contentType() != null
                        ? MediaType.parseMediaType(img.contentType())
                        : MediaType.IMAGE_JPEG)
                .header(HttpHeaders.CACHE_CONTROL,
                        CacheControl.maxAge(Duration.ofMinutes(5)).cachePrivate().getHeaderValue())
                .body(img.bytes());
    }
}
