package com.usco.parqueaderos_api.catalog.empresa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "origen_factura", uniqueConstraints =
        @UniqueConstraint(name = "uq_origenfactura", columnNames = {"empresa_id", "codigo"}))
public class OrigenFactura extends OpcionEmpresa {}
