package com.usco.parqueaderos_api.catalog.global.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "zona_horaria")
@Getter
@Setter
public class ZonaHoraria extends ItemCatalogo {

    @Column(name = "offset_horas")
    private Integer offsetHoras;
}
