package com.usco.parqueaderos_api.common.entity;

import com.usco.parqueaderos_api.catalog.entity.Estado;

import java.time.LocalDateTime;

/** Se da de baja sin borrarse: queda en estado ARCHIVADO con la fecha en que se archivó. */
public interface Archivable {

    void setEstado(Estado estado);

    void setArchivadoEn(LocalDateTime cuando);

    default void archivar(Estado archivado) {
        setEstado(archivado);
        setArchivadoEn(LocalDateTime.now());
    }
}
