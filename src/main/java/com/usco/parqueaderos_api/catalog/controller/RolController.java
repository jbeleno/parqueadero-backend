package com.usco.parqueaderos_api.catalog.controller;

import com.usco.parqueaderos_api.catalog.dto.CatalogoDTO;
import com.usco.parqueaderos_api.catalog.entity.Rol;
import com.usco.parqueaderos_api.catalog.repository.RolRepository;
import com.usco.parqueaderos_api.catalog.service.CatalogoSistemaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Catálogos del sistema")
@RestController
@RequestMapping("/api/roles")
class RolController extends CatalogoSistemaController<Rol, CatalogoDTO> {

    RolController(CatalogoSistemaService service, RolRepository repositorio) {
        super(service, repositorio, "Rol", CatalogoDTO::de);
    }
}
