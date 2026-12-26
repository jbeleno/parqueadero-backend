package com.usco.parqueaderos_api.catalog.global.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "moneda")
@AttributeOverride(name = "codigo", column = @Column(nullable = false, unique = true, length = 3))
@Getter
@Setter
public class Moneda extends ItemCatalogo {

    @Column(name = "simbolo", length = 200)
    private String simbolo;

    @Column(name = "decimales")
    private Integer decimales;
}
