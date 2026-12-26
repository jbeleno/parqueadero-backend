package com.usco.parqueaderos_api.catalog.global.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "genero")
@AttributeOverride(name = "codigo", column = @Column(nullable = false, unique = true, length = 10))
public class Genero extends ItemCatalogo {}
