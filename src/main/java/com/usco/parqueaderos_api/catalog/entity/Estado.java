package com.usco.parqueaderos_api.catalog.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "estado")
public class Estado extends CatalogoSistema {

    public static final String ARCHIVADO = "ARCHIVADO";

    public boolean archivado() {
        return ARCHIVADO.equals(getNombre());
    }
}
