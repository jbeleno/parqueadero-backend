package com.usco.parqueaderos_api.catalog.global.controller;

import com.usco.parqueaderos_api.catalog.global.entity.EmpresaCatalogoGlobalActivo;
import com.usco.parqueaderos_api.catalog.global.service.EmpresaCatalogoService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.booleano;
import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.numero;

/** Qué opciones comunes de cada catálogo acepta mi empresa. Por defecto, todas. */
@Tag(name = "Catálogos comunes")
@RestController
@RequestMapping("/api/empresa-catalogos")
@RequiredArgsConstructor
public class EmpresaCatalogoController {

    private final EmpresaCatalogoService service;

    /** Qué opciones de un catálogo ha aceptado o rechazado mi empresa. */
    @GetMapping("/{catalogo}")
    public ApiResponse<List<EmpresaCatalogoGlobalActivo>> listar(@PathVariable String catalogo) {
        return ApiResponse.ok(service.elecciones(catalogo), "Configuracion de " + catalogo + " de mi empresa");
    }

    /** Acepta o rechaza una opción. */
    @PutMapping("/{catalogo}")
    public ApiResponse<EmpresaCatalogoGlobalActivo> upsert(@PathVariable String catalogo,
                                                                           @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(
                service.elegir(catalogo, numero(body.get("itemId")), booleano(body.get("activo"), true)),
                "Configuracion actualizada");
    }

    /** Acepta todas las opciones de un catálogo. */
    @PostMapping("/{catalogo}/aceptar-todos")
    public ApiResponse<Integer> aceptarTodos(@PathVariable String catalogo) {
        int n = service.elegirTodas(catalogo, true);
        return ApiResponse.ok(n, "Activados " + n + " items globales");
    }

    /** Rechaza todas las opciones de un catálogo. */
    @PostMapping("/{catalogo}/rechazar-todos")
    public ApiResponse<Integer> rechazarTodos(@PathVariable String catalogo) {
        int n = service.elegirTodas(catalogo, false);
        return ApiResponse.ok(n, "Desactivados " + n + " items globales");
    }
}
