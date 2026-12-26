package com.usco.parqueaderos_api.catalog.controller;

import com.usco.parqueaderos_api.catalog.entity.CatalogoSistema;
import com.usco.parqueaderos_api.catalog.service.CatalogoSistemaService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.function.Function;

/** Los lee cualquiera con sesión y solo los cambia SUPER_ADMIN. */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
abstract class CatalogoSistemaController<T extends CatalogoSistema, R> {

    private static final String SUPER = "hasRole('SUPER_ADMIN')";

    private final CatalogoSistemaService service;
    private final JpaRepository<T, Long> repositorio;
    private final String nombre;
    private final Function<T, R> respuesta;

    @GetMapping
    public ResponseEntity<ApiResponse<List<R>>> listar() {
        return ResponseEntity.ok(ApiResponse.ok(service.listar(repositorio, respuesta)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<R>> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.obtener(repositorio, nombre, id, respuesta)));
    }

    @PreAuthorize(SUPER)
    @PostMapping
    public ResponseEntity<ApiResponse<R>> crear(@RequestBody T item) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(service.crear(repositorio, item, respuesta)));
    }

    @PreAuthorize(SUPER)
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<R>> actualizar(@PathVariable Long id, @RequestBody T item) {
        return ResponseEntity.ok(ApiResponse.ok(service.actualizar(repositorio, nombre, id, item, respuesta)));
    }

    @PreAuthorize(SUPER)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(repositorio, nombre, id);
        return ResponseEntity.noContent().build();
    }
}
