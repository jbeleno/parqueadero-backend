package com.usco.parqueaderos_api.common.util;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import org.springframework.data.repository.CrudRepository;

/** Busca por id y responde 404 con el nombre del recurso si no está. */
public final class Buscar {

    private Buscar() {}

    public static <T> T porId(CrudRepository<T, Long> repositorio, String recurso, Long id) {
        if (id == null) throw new BusinessException("Falta el id de " + recurso, "ERR_MISSING_FIELDS");
        return repositorio.findById(id).orElseThrow(() -> new ResourceNotFoundException(recurso, id));
    }

    /** Null si no se pidió ninguno. */
    public static <T> T opcional(CrudRepository<T, Long> repositorio, String recurso, Long id) {
        return id == null ? null : porId(repositorio, recurso, id);
    }
}
