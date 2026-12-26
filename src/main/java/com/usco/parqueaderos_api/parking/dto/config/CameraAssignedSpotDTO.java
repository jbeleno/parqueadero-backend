package com.usco.parqueaderos_api.parking.dto.config;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Un punto que ve una cámara y en qué parte de su imagen, de 0 a 1. Sin marco si todavía no se ha dibujado. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CameraAssignedSpotDTO {

    /** Id del punto de parqueo asignado (UUID nuevo o DB-id string). */
    private String spotId;

    /** Bounding box del spot dentro de la imagen. Null si no se dibujo o si se uso poligono. */
    private ImageBoxDTO imageBox;

    /** Las esquinas cuando el punto se ve en perspectiva: {@code [[x,y], …]}. */
    private List<List<Double>> imagePolygon;

    /** Constructor legacy usado por el reader tolerante (formato viejo: array de strings). */
    public CameraAssignedSpotDTO(String spotId, ImageBoxDTO imageBox) {
        this.spotId = spotId;
        this.imageBox = imageBox;
        this.imagePolygon = null;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImageBoxDTO {
        private Double x;   // [0..1] esquina superior izquierda
        private Double y;   // [0..1]
        private Double w;   // [0..1] ancho
        private Double h;   // [0..1] alto
    }
}
