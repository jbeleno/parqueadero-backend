package com.usco.parqueaderos_api.catalog.global.controller;

import com.usco.parqueaderos_api.catalog.global.entity.CanalOrigenReserva;
import com.usco.parqueaderos_api.catalog.global.entity.EstadoCivil;
import com.usco.parqueaderos_api.catalog.global.entity.Genero;
import com.usco.parqueaderos_api.catalog.global.entity.Moneda;
import com.usco.parqueaderos_api.catalog.global.entity.PaisCodigoPlaca;
import com.usco.parqueaderos_api.catalog.global.entity.RegimenTributario;
import com.usco.parqueaderos_api.catalog.global.entity.TipoAccesoDispositivo;
import com.usco.parqueaderos_api.catalog.global.entity.TipoDocumento;
import com.usco.parqueaderos_api.catalog.global.entity.TipoServicioVehiculo;
import com.usco.parqueaderos_api.catalog.global.entity.UnidadTarifa;
import com.usco.parqueaderos_api.catalog.global.entity.ZonaHoraria;
import com.usco.parqueaderos_api.catalog.global.service.CatalogoResolverService;
import com.usco.parqueaderos_api.catalog.global.service.CatalogosGlobales;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Las opciones de cada catálogo que ve la empresa de quien pregunta. */
@Tag(name = "Catálogos comunes")
@RestController
@RequestMapping("/api/catalogos")
@RequiredArgsConstructor
public class CatalogoGlobalController {

    private final CatalogoResolverService resolver;
    private final CatalogosGlobales catalogos;

    @GetMapping("/tipos-documento")
    public ApiResponse<List<TipoDocumento>> tiposDocumento() {
        return ApiResponse.ok(resolver.visibles(catalogos.tiposDocumento()), "Tipos de documento");
    }

    @GetMapping("/generos")
    public ApiResponse<List<Genero>> generos() {
        return ApiResponse.ok(resolver.visibles(catalogos.generos()), "Generos");
    }

    @GetMapping("/monedas")
    public ApiResponse<List<Moneda>> monedas() {
        return ApiResponse.ok(resolver.visibles(catalogos.monedas()), "Monedas");
    }

    @GetMapping("/zonas-horarias")
    public ApiResponse<List<ZonaHoraria>> zonasHorarias() {
        return ApiResponse.ok(resolver.visibles(catalogos.zonasHorarias()), "Zonas horarias");
    }

    @GetMapping("/unidades-tarifa")
    public ApiResponse<List<UnidadTarifa>> unidadesTarifa() {
        return ApiResponse.ok(resolver.visibles(catalogos.unidadesTarifa()), "Unidades de tarifa");
    }

    @GetMapping("/regimenes-tributarios")
    public ApiResponse<List<RegimenTributario>> regimenesTributarios() {
        return ApiResponse.ok(resolver.visibles(catalogos.regimenesTributarios()), "Regimenes tributarios");
    }

    @GetMapping("/estados-civiles")
    public ApiResponse<List<EstadoCivil>> estadosCiviles() {
        return ApiResponse.ok(resolver.visibles(catalogos.estadosCiviles()), "Estados civiles");
    }

    @GetMapping("/paises-placa")
    public ApiResponse<List<PaisCodigoPlaca>> paisesPlaca() {
        return ApiResponse.ok(resolver.visibles(catalogos.paisesPlaca()), "Paises de placa");
    }

    @GetMapping("/tipos-servicio-vehiculo")
    public ApiResponse<List<TipoServicioVehiculo>> tiposServicioVehiculo() {
        return ApiResponse.ok(resolver.visibles(catalogos.tiposServicioVehiculo()), "Tipos de servicio de vehiculo");
    }

    @GetMapping("/tipos-acceso-dispositivo")
    public ApiResponse<List<TipoAccesoDispositivo>> tiposAccesoDispositivo() {
        return ApiResponse.ok(resolver.visibles(catalogos.tiposAccesoDispositivo()), "Tipos de acceso de dispositivo");
    }

    @GetMapping("/canales-origen-reserva")
    public ApiResponse<List<CanalOrigenReserva>> canalesOrigenReserva() {
        return ApiResponse.ok(resolver.visibles(catalogos.canalesOrigenReserva()), "Canales de origen de reserva");
    }
}
