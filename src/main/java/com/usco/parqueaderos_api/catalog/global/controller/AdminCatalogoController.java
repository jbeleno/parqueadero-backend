package com.usco.parqueaderos_api.catalog.global.controller;

import com.usco.parqueaderos_api.catalog.global.entity.ItemCatalogo;
import com.usco.parqueaderos_api.catalog.global.service.CatalogoAdminService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Edición de los catálogos comunes y de los propios de una empresa. {@code catalogo} es su ruta: «monedas», «generos»… */
@Tag(name = "Catálogos comunes")
@RestController
@RequestMapping("/api/admin/catalogos")
@RequiredArgsConstructor
public class AdminCatalogoController {

    private final CatalogoAdminService service;

    @GetMapping("/{catalogo}")
    public ApiResponse<List<? extends ItemCatalogo>> listar(@PathVariable String catalogo) {
        return ApiResponse.ok(service.listar(catalogo), "Items de " + catalogo);
    }

    @GetMapping("/{catalogo}/{id}")
    public ApiResponse<ItemCatalogo> getById(@PathVariable String catalogo, @PathVariable Long id) {
        return ApiResponse.ok(service.obtener(catalogo, id), catalogo + " #" + id);
    }

    @PostMapping("/{catalogo}")
    public ApiResponse<ItemCatalogo> crear(@PathVariable String catalogo, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(service.crear(catalogo, body), "Item creado");
    }

    @PutMapping("/{catalogo}/{id}")
    public ApiResponse<ItemCatalogo> actualizar(@PathVariable String catalogo, @PathVariable Long id,
                                                                @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(service.actualizar(catalogo, id, body), "Item actualizado");
    }

    @PatchMapping("/{catalogo}/{id}/archivar")
    public ApiResponse<ItemCatalogo> archivar(@PathVariable String catalogo, @PathVariable Long id) {
        return ApiResponse.ok(service.activar(catalogo, id, false), "Item archivado");
    }

    @PatchMapping("/{catalogo}/{id}/desarchivar")
    public ApiResponse<ItemCatalogo> desarchivar(@PathVariable String catalogo, @PathVariable Long id) {
        return ApiResponse.ok(service.activar(catalogo, id, true), "Item restaurado");
    }
}
