package com.usco.parqueaderos_api.catalog.global.service;

import com.usco.parqueaderos_api.catalog.global.entity.ItemCatalogo;
import com.usco.parqueaderos_api.catalog.global.repository.ItemCatalogoRepository;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.booleano;
import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.entero;
import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.texto;
import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** @param propios los campos que solo tiene este catálogo y cómo se rellena cada uno */
public record Catalogo<T extends ItemCatalogo>(String ruta, String tabla, ItemCatalogoRepository<T> repositorio,
                                               Supplier<T> nuevo, Map<String, BiConsumer<T, Object>> propios) {

    /** Los comunes que siguen activos. */
    List<T> comunes() {
        return repositorio.findByEmpresaIdIsNullAndActivoTrueOrderByOrdenDisplayAsc();
    }

    List<T> todos(Long empresaId) {
        return repositorio.findByEmpresaIdIsNullOrEmpresaIdOrderByOrdenDisplayAsc(empresaId);
    }

    T porId(Long id) {
        return repositorio.findById(id).orElseThrow(() -> new ResourceNotFoundException(ruta + ":" + id));
    }

    T crear(Long empresaId, Map<String, Object> campos) {
        T item = nuevo.get();
        item.setEmpresaId(empresaId);
        item.setCodigo(texto(campos.get("codigo")));
        item.setNombre(texto(campos.get("nombre")));
        item.setDescripcion(texto(campos.get("descripcion")));
        item.setOrdenDisplay(entero(campos.get("ordenDisplay")));
        item.setActivo(booleano(campos.get("activo"), true));
        propios.forEach((campo, asignar) -> asignar.accept(item, campos.get(campo)));
        return repositorio.save(item);
    }

    /** Solo cambia los campos que vienen. */
    T actualizar(T item, Map<String, Object> campos) {
        if (campos.containsKey("codigo")) item.setCodigo(texto(campos.get("codigo")));
        if (campos.containsKey("nombre")) item.setNombre(texto(campos.get("nombre")));
        if (campos.containsKey("descripcion")) item.setDescripcion(texto(campos.get("descripcion")));
        if (campos.containsKey("ordenDisplay")) item.setOrdenDisplay(entero(campos.get("ordenDisplay")));
        if (campos.containsKey("activo")) item.setActivo(booleano(campos.get("activo"), true));
        propios.forEach((campo, asignar) -> {
            if (campos.containsKey(campo)) asignar.accept(item, campos.get(campo));
        });
        return repositorio.saveAndFlush(item);
    }
}
