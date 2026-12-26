package com.usco.parqueaderos_api.catalog.global.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.global.entity.ItemCatalogo;
import com.usco.parqueaderos_api.catalog.global.repository.EmpresaCatalogoGlobalActivoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Las opciones de un catálogo que ve una empresa: las comunes que no haya rechazado y las suyas. */
@Service
@RequiredArgsConstructor
public class CatalogoResolverService {

    private final EmpresaCatalogoGlobalActivoRepository elecciones;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public <T extends ItemCatalogo> List<T> visibles(Catalogo<T> catalogo) {
        Long empresaId = acceso.miEmpresaId();
        if (empresaId == null) return catalogo.comunes();
        Set<Long> rechazadas = elecciones.findByEmpresaIdAndCatalogo(empresaId, catalogo.tabla()).stream()
                .filter(eleccion -> Boolean.FALSE.equals(eleccion.getActivo()))
                .map(eleccion -> eleccion.getItemId())
                .collect(Collectors.toSet());
        return Stream.concat(
                catalogo.comunes().stream().filter(item -> !rechazadas.contains(item.getId())),
                catalogo.repositorio().findByEmpresaIdAndActivoTrueOrderByOrdenDisplayAsc(empresaId).stream()).toList();
    }
}
