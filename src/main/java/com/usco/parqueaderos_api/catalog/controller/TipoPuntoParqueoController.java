package com.usco.parqueaderos_api.catalog.controller;

import com.usco.parqueaderos_api.catalog.dto.CatalogoDTO;
import com.usco.parqueaderos_api.catalog.entity.TipoPuntoParqueo;
import com.usco.parqueaderos_api.catalog.repository.TipoPuntoParqueoRepository;
import com.usco.parqueaderos_api.catalog.service.CatalogoSistemaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Catálogos del sistema")
@RestController
@RequestMapping("/api/tipos-punto-parqueo")
class TipoPuntoParqueoController extends CatalogoSistemaController<TipoPuntoParqueo, CatalogoDTO> {

    TipoPuntoParqueoController(CatalogoSistemaService service, TipoPuntoParqueoRepository repositorio) {
        super(service, repositorio, "TipoPuntoParqueo", CatalogoDTO::de);
    }
}
