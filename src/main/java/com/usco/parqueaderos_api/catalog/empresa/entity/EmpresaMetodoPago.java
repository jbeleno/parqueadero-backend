package com.usco.parqueaderos_api.catalog.empresa.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "empresa_metodo_pago", uniqueConstraints =
        @UniqueConstraint(name = "uq_empresametodopago", columnNames = {"empresa_id", "codigo"}))
public class EmpresaMetodoPago extends OpcionEmpresa {}
