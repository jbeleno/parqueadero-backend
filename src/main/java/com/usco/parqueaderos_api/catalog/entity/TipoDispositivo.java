package com.usco.parqueaderos_api.catalog.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "tipo_dispositivo")
public class TipoDispositivo extends CatalogoConEstado {}
