package com.usco.parqueaderos_api.catalog.controller;

import com.usco.parqueaderos_api.catalog.dto.CatalogoDTO;
import com.usco.parqueaderos_api.catalog.entity.TipoDispositivo;
import com.usco.parqueaderos_api.catalog.repository.TipoDispositivoRepository;
import com.usco.parqueaderos_api.catalog.service.CatalogoSistemaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Catálogos del sistema")
@RestController
@RequestMapping("/api/tipos-dispositivo")
class TipoDispositivoController extends CatalogoSistemaController<TipoDispositivo, CatalogoDTO> {

    TipoDispositivoController(CatalogoSistemaService service, TipoDispositivoRepository repositorio) {
        super(service, repositorio, "TipoDispositivo", CatalogoDTO::de);
    }
}
