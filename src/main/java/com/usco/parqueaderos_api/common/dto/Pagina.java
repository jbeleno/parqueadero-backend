package com.usco.parqueaderos_api.common.dto;

import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;

import java.util.List;

/** El trozo que se pide de un listado. Sin {@code page} ni {@code size} llega entero. */
public record Pagina(
        @Parameter(description = "Página, desde 0. Sin page ni size el listado llega entero") Integer page,
        @Parameter(description = "Filas por página, entre 1 y 200. Por defecto, 50") Integer size,
        @Parameter(description = "true para empezar por lo más nuevo") Boolean recientes) {

    public static final String TOTAL = "X-Total-Count";
    private static final int POR_DEFECTO = 50;
    private static final int MAXIMO = 200;

    public Pageable porId() {
        Sort orden = Sort.by(Boolean.TRUE.equals(recientes) ? Sort.Direction.DESC : Sort.Direction.ASC, "id");
        if (page == null && size == null) return Pageable.unpaged(orden);
        return PageRequest.of(page == null ? 0 : Math.max(0, page),
                size == null ? POR_DEFECTO : Math.clamp(size, 1, MAXIMO), orden);
    }

    /** El cuerpo es la lista de siempre; cuántas filas hay en total va en una cabecera. */
    public static <T> ResponseEntity<ApiResponse<List<T>>> respuesta(Page<T> pagina) {
        return ResponseEntity.ok().header(TOTAL, String.valueOf(pagina.getTotalElements()))
                .body(ApiResponse.ok(pagina.getContent()));
    }
}
