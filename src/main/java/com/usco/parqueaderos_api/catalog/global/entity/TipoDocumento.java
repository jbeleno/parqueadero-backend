package com.usco.parqueaderos_api.catalog.global.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "tipo_documento")
@AttributeOverride(name = "codigo", column = @Column(nullable = false, unique = true, length = 20))
@Getter
@Setter
public class TipoDocumento extends ItemCatalogo {

    @Column(name = "aplica_persona", nullable = false)
    private Boolean aplicaPersona = true;

    @Column(name = "aplica_empresa", nullable = false)
    private Boolean aplicaEmpresa = true;
}
