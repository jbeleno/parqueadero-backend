package com.usco.parqueaderos_api.catalog.controller;

import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.catalog.service.CatalogoSistemaService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/estados")
class EstadoController extends CatalogoSistemaController<Estado, Estado> {

    EstadoController(CatalogoSistemaService service, EstadoRepository repositorio) {
        super(service, repositorio, "Estado", item -> item);
    }
}
