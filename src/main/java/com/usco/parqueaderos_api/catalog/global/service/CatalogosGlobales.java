package com.usco.parqueaderos_api.catalog.global.service;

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
import com.usco.parqueaderos_api.catalog.global.repository.CanalOrigenReservaRepository;
import com.usco.parqueaderos_api.catalog.global.repository.EstadoCivilRepository;
import com.usco.parqueaderos_api.catalog.global.repository.GeneroRepository;
import com.usco.parqueaderos_api.catalog.global.repository.MonedaRepository;
import com.usco.parqueaderos_api.catalog.global.repository.PaisCodigoPlacaRepository;
import com.usco.parqueaderos_api.catalog.global.repository.RegimenTributarioRepository;
import com.usco.parqueaderos_api.catalog.global.repository.TipoAccesoDispositivoRepository;
import com.usco.parqueaderos_api.catalog.global.repository.TipoDocumentoRepository;
import com.usco.parqueaderos_api.catalog.global.repository.TipoServicioVehiculoRepository;
import com.usco.parqueaderos_api.catalog.global.repository.UnidadTarifaRepository;
import com.usco.parqueaderos_api.catalog.global.repository.ZonaHorariaRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.booleano;
import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.entero;
import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.texto;

/** Los catálogos que comparten todas las empresas: su ruta en la API, su tabla y sus campos propios. */
@Component
@Getter
@Accessors(fluent = true)
public class CatalogosGlobales {

    private final Catalogo<TipoDocumento> tiposDocumento;
    private final Catalogo<Genero> generos;
    private final Catalogo<Moneda> monedas;
    private final Catalogo<ZonaHoraria> zonasHorarias;
    private final Catalogo<UnidadTarifa> unidadesTarifa;
    private final Catalogo<RegimenTributario> regimenesTributarios;
    private final Catalogo<EstadoCivil> estadosCiviles;
    private final Catalogo<PaisCodigoPlaca> paisesPlaca;
    private final Catalogo<TipoServicioVehiculo> tiposServicioVehiculo;
    private final Catalogo<TipoAccesoDispositivo> tiposAccesoDispositivo;
    private final Catalogo<CanalOrigenReserva> canalesOrigenReserva;

    private final List<Catalogo<?>> todos;

    CatalogosGlobales(TipoDocumentoRepository tiposDocumentoRepo, GeneroRepository generosRepo,
                      MonedaRepository monedasRepo, ZonaHorariaRepository zonasHorariasRepo,
                      UnidadTarifaRepository unidadesTarifaRepo, RegimenTributarioRepository regimenesTributariosRepo,
                      EstadoCivilRepository estadosCivilesRepo, PaisCodigoPlacaRepository paisesPlacaRepo,
                      TipoServicioVehiculoRepository tiposServicioVehiculoRepo, TipoAccesoDispositivoRepository tiposAccesoDispositivoRepo,
                      CanalOrigenReservaRepository canalesOrigenReservaRepo) {
        tiposDocumento = new Catalogo<>("tipos-documento", "tipo_documento", tiposDocumentoRepo, TipoDocumento::new,
                Map.of(
                "aplicaPersona", (t, v) -> t.setAplicaPersona(booleano(v, true)),
                "aplicaEmpresa", (t, v) -> t.setAplicaEmpresa(booleano(v, false))));
        generos = new Catalogo<>("generos", "genero", generosRepo, Genero::new, Map.of());
        monedas = new Catalogo<>("monedas", "moneda", monedasRepo, Moneda::new, Map.of(
                "simbolo", (m, v) -> m.setSimbolo(texto(v)), "decimales", (m, v) -> m.setDecimales(entero(v))));
        zonasHorarias = new Catalogo<>("zonas-horarias", "zona_horaria", zonasHorariasRepo, ZonaHoraria::new,
                Map.of("offsetHoras", (z, v) -> z.setOffsetHoras(entero(v))));
        unidadesTarifa = new Catalogo<>("unidades-tarifa", "unidad_tarifa", unidadesTarifaRepo, UnidadTarifa::new,
                Map.of("minutos", (u, v) -> u.setMinutos(entero(v))));
        regimenesTributarios = new Catalogo<>("regimenes-tributarios", "regimen_tributario",
                regimenesTributariosRepo, RegimenTributario::new,
                Map.of("paisCodigo", (r, v) -> r.setPaisCodigo(texto(v))));
        estadosCiviles = new Catalogo<>("estados-civiles", "estado_civil", estadosCivilesRepo, EstadoCivil::new,
                Map.of());
        paisesPlaca = new Catalogo<>("paises-placa", "pais_codigo_placa", paisesPlacaRepo, PaisCodigoPlaca::new,
                Map.of("regexPlaca", (p, v) -> p.setRegexPlaca(texto(v))));
        tiposServicioVehiculo = new Catalogo<>("tipos-servicio-vehiculo", "tipo_servicio_vehiculo",
                tiposServicioVehiculoRepo, TipoServicioVehiculo::new,
                Map.of());
        tiposAccesoDispositivo = new Catalogo<>("tipos-acceso-dispositivo", "tipo_acceso_dispositivo",
                tiposAccesoDispositivoRepo, TipoAccesoDispositivo::new,
                Map.of("icono", (t, v) -> t.setIcono(texto(v))));
        canalesOrigenReserva = new Catalogo<>("canales-origen-reserva", "canal_origen_reserva",
                canalesOrigenReservaRepo, CanalOrigenReserva::new,
                Map.of("icono", (c, v) -> c.setIcono(texto(v))));
        todos = List.of(tiposDocumento, generos, monedas, zonasHorarias, unidadesTarifa,
                regimenesTributarios, estadosCiviles, paisesPlaca, tiposServicioVehiculo,
                tiposAccesoDispositivo, canalesOrigenReserva);
    }

    public Catalogo<?> deRuta(String ruta) {
        return todos.stream().filter(c -> c.ruta().equals(ruta)).findFirst()
                .orElseThrow(() -> desconocido(ruta, todos.stream().map(Catalogo::ruta).toList()));
    }

    /** Acepta la ruta («tipos-documento») y el nombre con el que se guarda («tipo_documento»). */
    public Catalogo<?> deRutaONombre(String nombre) {
        return todos.stream().filter(c -> c.ruta().equals(nombre) || c.tabla().equals(nombre)).findFirst()
                .orElseThrow(() -> desconocido(nombre, todos.stream().map(Catalogo::tabla).toList()));
    }

    private static BusinessException desconocido(String nombre, List<String> validos) {
        return new BusinessException("Catalogo desconocido: " + nombre + ". Validos: " + validos, "ERR_CATALOG_UNKNOWN");
    }
}
