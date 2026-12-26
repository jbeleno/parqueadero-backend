package com.usco.parqueaderos_api.placa.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.placa.dto.NuevaPlacaEspecial;
import com.usco.parqueaderos_api.placa.dto.PlacaEspecialDTO;
import com.usco.parqueaderos_api.placa.service.PlacasEspecialesService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Placas que no pueden entrar (VETADA) o a las que no se cobra (EXENTA). */
@Tag(name = "Placas vetadas y exentas")
@RestController
@RequestMapping("/api/parqueaderos/{parqueaderoId}/placas-especiales")
@RequiredArgsConstructor
public class PlacaEspecialController {

    private final PlacasEspecialesService service;

    /** Las placas vetadas y exentas de un parqueadero. */
    @GetMapping
    public ApiResponse<List<PlacaEspecialDTO>> lista(@PathVariable Long parqueaderoId) {
        return ApiResponse.ok(service.lista(parqueaderoId));
    }

    /** Veta una placa o la exime de pago, con su motivo. Solo quien administra el parqueadero. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PlacaEspecialDTO> anadir(@PathVariable Long parqueaderoId,
                                                                @Valid @RequestBody NuevaPlacaEspecial nueva) {
        return ApiResponse.ok(service.anadir(parqueaderoId, nueva));
    }

    /** Quita una placa de la lista. Solo quien administra el parqueadero. */
    @DeleteMapping("/{id}")
    public ApiResponse<PlacaEspecialDTO> quitar(@PathVariable Long parqueaderoId, @PathVariable Long id) {
        return ApiResponse.ok(service.quitar(parqueaderoId, id), "Placa fuera de la lista");
    }
}
