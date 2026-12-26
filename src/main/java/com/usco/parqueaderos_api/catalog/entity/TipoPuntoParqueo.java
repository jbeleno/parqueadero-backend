package com.usco.parqueaderos_api.catalog.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "tipo_punto_parqueo")
public class TipoPuntoParqueo extends CatalogoConEstado {}
