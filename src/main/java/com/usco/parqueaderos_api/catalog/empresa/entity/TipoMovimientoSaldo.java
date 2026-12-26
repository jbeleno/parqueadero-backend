package com.usco.parqueaderos_api.catalog.empresa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "tipo_movimiento_saldo", uniqueConstraints =
        @UniqueConstraint(name = "uq_tipomovimientosaldo", columnNames = {"empresa_id", "codigo"}))
@Getter
@Setter
public class TipoMovimientoSaldo extends OpcionEmpresa {

    @Column(name = "es_ingreso", nullable = false)
    private Boolean esIngreso = true;
}
