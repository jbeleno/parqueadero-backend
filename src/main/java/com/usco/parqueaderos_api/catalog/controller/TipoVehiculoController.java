package com.usco.parqueaderos_api.catalog.controller;

import com.usco.parqueaderos_api.catalog.entity.TipoVehiculo;
import com.usco.parqueaderos_api.catalog.repository.TipoVehiculoRepository;
import com.usco.parqueaderos_api.catalog.service.CatalogoSistemaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Catálogos del sistema")
@RestController
@RequestMapping("/api/tipos-vehiculo")
class TipoVehiculoController extends CatalogoSistemaController<TipoVehiculo, TipoVehiculo> {

    TipoVehiculoController(CatalogoSistemaService service, TipoVehiculoRepository repositorio) {
        super(service, repositorio, "TipoVehiculo", item -> item);
    }
}
