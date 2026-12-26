package com.usco.parqueaderos_api.parking.configuracion;

import com.usco.parqueaderos_api.parking.dto.config.CameraAssignedSpotDTO;
import com.usco.parqueaderos_api.parking.dto.config.CameraConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.CoordinateDTO;
import com.usco.parqueaderos_api.parking.dto.config.ParkingSpotCoordsDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lo que el diseño guarda como JSON en columnas de texto: coordenadas y puntos que ve cada cámara. */
@Component
@RequiredArgsConstructor
@Slf4j
public class ParkingConfigCodec {

    private final JsonMapper jsonMapper;

    public String serializeJson(Object obj) {
        if (obj == null) return null;
        try {
            return jsonMapper.writeValueAsString(obj);
        } catch (JacksonException e) {
            log.warn("Error serializando: {}", e.getMessage());
            return null;
        }
    }

    public List<CoordinateDTO> deserializeCoordList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return jsonMapper.readValue(json, new TypeReference<List<CoordinateDTO>>() {});
        } catch (JacksonException e) {
            log.warn("Error deserializando coordenadas: {}", e.getMessage());
            return List.of();
        }
    }

    public ParkingSpotCoordsDTO deserializeSpotCoords(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return jsonMapper.readValue(json, ParkingSpotCoordsDTO.class);
        } catch (JacksonException e) {
            log.warn("Error deserializando coordenadas de punto: {}", e.getMessage());
            return null;
        }
    }

    /** Serializa nx/ny/nw/nh a JSON, omitiendo nulls. */
    public String serializeCameraCoords(CameraConfigDTO dto) {
        if (dto.getNx() == null && dto.getNy() == null
                && dto.getNw() == null && dto.getNh() == null) {
            return null;
        }
        Map<String, Double> map = new HashMap<>();
        if (dto.getNx() != null) map.put("nx", dto.getNx());
        if (dto.getNy() != null) map.put("ny", dto.getNy());
        if (dto.getNw() != null) map.put("nw", dto.getNw());
        if (dto.getNh() != null) map.put("nh", dto.getNh());
        return serializeJson(map);
    }

    public Map<String, Double> deserializeCameraCoords(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return jsonMapper.readValue(json, new TypeReference<Map<String, Double>>() {});
        } catch (JacksonException e) {
            log.warn("Error deserializando coordenadas de camara: {}", e.getMessage());
            return null;
        }
    }

    /** Hay dos formatos guardados: {@code ["117"]} y {@code [{"spotId": "117", "imageBox": …}]}. */
    public List<CameraAssignedSpotDTO> deserializeAssignedSpots(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            JsonNode root = jsonMapper.readTree(json);
            if (!root.isArray() || root.isEmpty()) return List.of();
            JsonNode first = root.get(0);
            if (first.isString()) {
                // Legacy
                List<CameraAssignedSpotDTO> out = new ArrayList<>();
                for (JsonNode n : root) {
                    out.add(new CameraAssignedSpotDTO(n.asString(), null));
                }
                return out;
            }
            return jsonMapper.readValue(json,
                    new TypeReference<List<CameraAssignedSpotDTO>>() {});
        } catch (JacksonException e) {
            log.warn("Error deserializando assignedSpots: {}", e.getMessage());
            return List.of();
        }
    }
}
