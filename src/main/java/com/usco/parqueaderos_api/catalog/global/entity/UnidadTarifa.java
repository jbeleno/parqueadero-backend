package com.usco.parqueaderos_api.catalog.global.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "unidad_tarifa")
@AttributeOverride(name = "codigo", column = @Column(nullable = false, unique = true, length = 20))
@Getter
@Setter
public class UnidadTarifa extends ItemCatalogo {

    @Column(name = "minutos")
    private Integer minutos;
}
