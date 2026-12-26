package com.usco.parqueaderos_api.catalog.global.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "tipo_acceso_dispositivo")
@Getter
@Setter
public class TipoAccesoDispositivo extends ItemCatalogo {

    @Column(length = 50)
    private String icono;
}
