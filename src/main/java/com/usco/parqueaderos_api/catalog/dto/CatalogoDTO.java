package com.usco.parqueaderos_api.catalog.dto;

import com.usco.parqueaderos_api.catalog.entity.CatalogoConEstado;
import com.usco.parqueaderos_api.catalog.entity.Estado;

public record CatalogoDTO(Long id, String nombre, String descripcion, Long estadoId, String estadoNombre) {

    public static CatalogoDTO de(CatalogoConEstado item) {
        Estado estado = item.getEstado();
        return new CatalogoDTO(item.getId(), item.getNombre(), item.getDescripcion(),
                estado == null ? null : estado.getId(), estado == null ? null : estado.getNombre());
    }
}
