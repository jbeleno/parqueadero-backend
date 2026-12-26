package com.usco.parqueaderos_api.auth.controller;

import com.usco.parqueaderos_api.auth.dto.AsignacionDTO;
import com.usco.parqueaderos_api.auth.entity.UsuarioParqueadero;
import com.usco.parqueaderos_api.auth.service.UsuarioParqueaderoService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Personal")
@RestController
@RequestMapping("/api/admin/asignaciones")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
public class AsignacionController {

    private final UsuarioParqueaderoService service;

    /** Pone a una persona a trabajar en un parqueadero, como ADMIN_PARQUEADERO u OPERARIO_CAJA. */
    @PostMapping
    public ApiResponse<Map<String, Object>> asignar(@RequestBody AsignarRequest req) {
        UsuarioParqueadero up = service.asignar(req.getUsuarioId(), req.getParqueaderoId(), req.getRolId());
        return ApiResponse.ok(Map.of(
                "usuarioId", up.getUsuario().getId(),
                "parqueaderoId", up.getParqueadero().getId(),
                "rolId", up.getRol().getId(),
                "rolNombre", up.getRol().getNombre(),
                "activo", up.getActivo(),
                "asignadoEn", up.getAsignadoEn().toString()
        ));
    }

    /** Quita a una persona de un parqueadero. La asignación queda en el historial, con su motivo. */
    @DeleteMapping("/usuario/{usuarioId}/parqueadero/{parqueaderoId}/rol/{rolId}")
    public ApiResponse<Void> desasignar(
            @PathVariable Long usuarioId,
            @PathVariable Long parqueaderoId,
            @PathVariable Long rolId,
            @RequestParam String motivo) {
        service.desasignar(usuarioId, parqueaderoId, rolId, motivo);
        return ApiResponse.ok(null, "Asignacion desactivada");
    }

    /** Dónde trabaja y ha trabajado una persona. */
    @GetMapping("/usuario/{usuarioId}")
    public ApiResponse<List<AsignacionDTO>> deUsuario(@PathVariable Long usuarioId) {
        return ApiResponse.ok(service.asignacionesDeUsuario(usuarioId));
    }

    @Data
    public static class AsignarRequest {
        private Long usuarioId;
        private Long parqueaderoId;
        private Long rolId;
    }
}
