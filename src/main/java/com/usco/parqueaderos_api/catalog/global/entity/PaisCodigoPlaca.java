package com.usco.parqueaderos_api.catalog.global.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "pais_codigo_placa")
@AttributeOverride(name = "codigo", column = @Column(nullable = false, unique = true, length = 2))
@Getter
@Setter
public class PaisCodigoPlaca extends ItemCatalogo {

    @Column(name = "regex_placa", length = 200)
    private String regexPlaca;
}
