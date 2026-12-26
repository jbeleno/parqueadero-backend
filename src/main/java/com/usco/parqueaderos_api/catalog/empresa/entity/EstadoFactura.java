package com.usco.parqueaderos_api.catalog.empresa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "estado_factura", uniqueConstraints =
        @UniqueConstraint(name = "uq_estadofactura", columnNames = {"empresa_id", "codigo"}))
@Getter
@Setter
public class EstadoFactura extends OpcionEmpresa {

    @Column(name = "es_final", nullable = false)
    private Boolean esFinal = false;
}
