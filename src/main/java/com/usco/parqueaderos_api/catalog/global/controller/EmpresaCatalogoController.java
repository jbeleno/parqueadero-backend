package com.usco.parqueaderos_api.catalog.global.controller;

import com.usco.parqueaderos_api.catalog.global.entity.EmpresaCatalogoGlobalActivo;
import com.usco.parqueaderos_api.catalog.global.service.EmpresaCatalogoService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.booleano;
import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.numero;

/** Qué opciones comunes de cada catálogo acepta mi empresa. Por defecto, todas. */
@RestController
@RequestMapping("/api/empresa-catalogos")
@RequiredArgsConstructor
public class EmpresaCatalogoController {

    private final EmpresaCatalogoService service;

    @GetMapping("/{catalogo}")
    public ResponseEntity<ApiResponse<List<EmpresaCatalogoGlobalActivo>>> listar(@PathVariable String catalogo) {
        return ResponseEntity.ok(ApiResponse.ok(service.elecciones(catalogo),
                "Configuracion de " + catalogo + " de mi empresa"));
    }

    @PutMapping("/{catalogo}")
    public ResponseEntity<ApiResponse<EmpresaCatalogoGlobalActivo>> upsert(@PathVariable String catalogo,
                                                                           @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.elegir(catalogo, numero(body.get("itemId")), booleano(body.get("activo"), true)),
                "Configuracion actualizada"));
    }

    @PostMapping("/{catalogo}/aceptar-todos")
    public ResponseEntity<ApiResponse<Integer>> aceptarTodos(@PathVariable String catalogo) {
        int n = service.elegirTodas(catalogo, true);
        return ResponseEntity.ok(ApiResponse.ok(n, "Activados " + n + " items globales"));
    }

    @PostMapping("/{catalogo}/rechazar-todos")
    public ResponseEntity<ApiResponse<Integer>> rechazarTodos(@PathVariable String catalogo) {
        int n = service.elegirTodas(catalogo, false);
        return ResponseEntity.ok(ApiResponse.ok(n, "Desactivados " + n + " items globales"));
    }
}
