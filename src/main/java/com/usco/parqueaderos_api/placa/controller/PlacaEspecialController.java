package com.usco.parqueaderos_api.placa.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.placa.dto.NuevaPlacaEspecial;
import com.usco.parqueaderos_api.placa.dto.PlacaEspecialDTO;
import com.usco.parqueaderos_api.placa.service.PlacasEspecialesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Placas que no pueden entrar (VETADA) o a las que no se cobra (EXENTA). */
@RestController
@RequestMapping("/api/parqueaderos/{parqueaderoId}/placas-especiales")
@RequiredArgsConstructor
public class PlacaEspecialController {

    private final PlacasEspecialesService service;

    @GetMapping
    public ResponseEntity<ApiResponse<List<PlacaEspecialDTO>>> lista(@PathVariable Long parqueaderoId) {
        return ResponseEntity.ok(ApiResponse.ok(service.lista(parqueaderoId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PlacaEspecialDTO>> anadir(@PathVariable Long parqueaderoId,
                                                                @Valid @RequestBody NuevaPlacaEspecial nueva) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.anadir(parqueaderoId, nueva)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<PlacaEspecialDTO>> quitar(@PathVariable Long parqueaderoId, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.quitar(parqueaderoId, id), "Placa fuera de la lista"));
    }
}
