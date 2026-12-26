package com.usco.parqueaderos_api.catalog.empresa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "estado_pago", uniqueConstraints =
        @UniqueConstraint(name = "uq_estadopago", columnNames = {"empresa_id", "codigo"}))
@Getter
@Setter
public class EstadoPago extends OpcionEmpresa {

    @Column(name = "es_final", nullable = false)
    private Boolean esFinal = false;
}
