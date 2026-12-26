package com.usco.parqueaderos_api.catalog.empresa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "tipo_resolucion_dian", uniqueConstraints =
        @UniqueConstraint(name = "uq_tipo_resolucion_dian", columnNames = {"empresa_id", "codigo"}))
public class TipoResolucionDian extends OpcionEmpresa {}
