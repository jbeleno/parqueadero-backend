package com.usco.parqueaderos_api.common.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@Tag(name = "Estado")
@RestController
@RequestMapping("/api")
public class HealthController {

    @Value("${app.version}")
    private String version;

    /** Que la API responde, y qué versión es. */
    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> info = Map.of(
                "status", "UP",
                "timestamp", LocalDateTime.now().toString(),
                "app", "parqueaderos-api",
                "version", version
        );
        return ApiResponse.ok(info, "Servicio activo");
    }
}
