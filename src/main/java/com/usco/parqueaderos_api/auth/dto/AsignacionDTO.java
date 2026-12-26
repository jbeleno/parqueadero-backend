package com.usco.parqueaderos_api.auth.dto;

import com.usco.parqueaderos_api.auth.entity.UsuarioParqueadero;

import java.time.LocalDateTime;

public record AsignacionDTO(Long parqueaderoId, String parqueaderoNombre, Long rolId, String rolNombre, Boolean activo,
                            String asignadoEn, String desasignadoEn, String motivoDesasignacion) {

    public static AsignacionDTO de(UsuarioParqueadero asignacion) {
        return new AsignacionDTO(asignacion.getParqueadero().getId(), asignacion.getParqueadero().getNombre(),
                asignacion.getRol().getId(), asignacion.getRol().getNombre(), asignacion.getActivo(),
                texto(asignacion.getAsignadoEn()), texto(asignacion.getDesasignadoEn()), asignacion.getMotivoDesasignacion());
    }

    private static String texto(LocalDateTime fecha) {
        return fecha == null ? null : fecha.toString();
    }
}
