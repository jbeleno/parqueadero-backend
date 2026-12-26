package com.usco.parqueaderos_api.catalog.global.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "regimen_tributario")
@AttributeOverride(name = "descripcion", column = @Column(length = 200))
@Getter
@Setter
public class RegimenTributario extends ItemCatalogo {

    @Column(name = "pais_codigo", length = 200)
    private String paisCodigo;
}
