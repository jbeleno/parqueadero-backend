package com.usco.parqueaderos_api.catalog.empresa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "tipo_descuento_convenio", uniqueConstraints =
        @UniqueConstraint(name = "uq_tipodescuentoconvenio", columnNames = {"empresa_id", "codigo"}))
public class TipoDescuentoConvenio extends OpcionEmpresa {}
