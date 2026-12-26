package com.usco.parqueaderos_api.common.entity;

import com.usco.parqueaderos_api.catalog.entity.Estado;

import java.time.LocalDateTime;

/** Se da de baja sin borrarse: queda en estado ARCHIVADO con la fecha en que se archivó. */
public interface Archivable {

    void setEstado(Estado estado);

    LocalDateTime getArchivadoEn();

    void setArchivadoEn(LocalDateTime cuando);

    /** La fecha acompaña al estado: se pone al archivar y se quita al volver. */
    default void pasarA(Estado nuevo) {
        setEstado(nuevo);
        if (!Estado.ARCHIVADO.equals(nuevo.getNombre())) setArchivadoEn(null);
        else if (getArchivadoEn() == null) setArchivadoEn(LocalDateTime.now());
    }
}
