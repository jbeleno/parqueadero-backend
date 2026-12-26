package com.usco.parqueaderos_api.catalog.global.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "estado_civil")
@AttributeOverride(name = "codigo", column = @Column(nullable = false, unique = true, length = 20))
public class EstadoCivil extends ItemCatalogo {}
