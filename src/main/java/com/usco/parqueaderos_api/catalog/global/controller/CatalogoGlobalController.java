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
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Las opciones de cada catálogo que ve la empresa de quien pregunta. */
@RestController
@RequestMapping("/api/catalogos")
@RequiredArgsConstructor
public class CatalogoGlobalController {

    private final CatalogoResolverService resolver;
    private final CatalogosGlobales catalogos;

    @GetMapping("/tipos-documento")
    public ResponseEntity<ApiResponse<List<TipoDocumento>>> tiposDocumento() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.tiposDocumento()),
                "Tipos de documento"));
    }

    @GetMapping("/generos")
    public ResponseEntity<ApiResponse<List<Genero>>> generos() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.generos()),
                "Generos"));
    }

    @GetMapping("/monedas")
    public ResponseEntity<ApiResponse<List<Moneda>>> monedas() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.monedas()),
                "Monedas"));
    }

    @GetMapping("/zonas-horarias")
    public ResponseEntity<ApiResponse<List<ZonaHoraria>>> zonasHorarias() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.zonasHorarias()),
                "Zonas horarias"));
    }

    @GetMapping("/unidades-tarifa")
    public ResponseEntity<ApiResponse<List<UnidadTarifa>>> unidadesTarifa() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.unidadesTarifa()),
                "Unidades de tarifa"));
    }

    @GetMapping("/regimenes-tributarios")
    public ResponseEntity<ApiResponse<List<RegimenTributario>>> regimenesTributarios() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.regimenesTributarios()),
                "Regimenes tributarios"));
    }

    @GetMapping("/estados-civiles")
    public ResponseEntity<ApiResponse<List<EstadoCivil>>> estadosCiviles() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.estadosCiviles()),
                "Estados civiles"));
    }

    @GetMapping("/paises-placa")
    public ResponseEntity<ApiResponse<List<PaisCodigoPlaca>>> paisesPlaca() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.paisesPlaca()),
                "Paises de placa"));
    }

    @GetMapping("/tipos-servicio-vehiculo")
    public ResponseEntity<ApiResponse<List<TipoServicioVehiculo>>> tiposServicioVehiculo() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.tiposServicioVehiculo()),
                "Tipos de servicio de vehiculo"));
    }

    @GetMapping("/tipos-acceso-dispositivo")
    public ResponseEntity<ApiResponse<List<TipoAccesoDispositivo>>> tiposAccesoDispositivo() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.tiposAccesoDispositivo()),
                "Tipos de acceso de dispositivo"));
    }

    @GetMapping("/canales-origen-reserva")
    public ResponseEntity<ApiResponse<List<CanalOrigenReserva>>> canalesOrigenReserva() {
        return ResponseEntity.ok(ApiResponse.ok(
                resolver.visibles(catalogos.canalesOrigenReserva()),
                "Canales de origen de reserva"));
    }
}
