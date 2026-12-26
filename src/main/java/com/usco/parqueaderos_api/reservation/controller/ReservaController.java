package com.usco.parqueaderos_api.reservation.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.common.dto.Pagina;
import com.usco.parqueaderos_api.reservation.dto.ReservaDTO;
import com.usco.parqueaderos_api.reservation.service.ReservaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Reservas")
@RestController
@RequestMapping("/api/reservas")
@RequiredArgsConstructor
public class ReservaController {

    private final ReservaService reservaService;

    /** Las reservas que ve quien pregunta. */
    @GetMapping
    public ResponseEntity<ApiResponse<List<ReservaDTO>>> getAll(@ParameterObject Pagina pagina,
            @RequestParam(required = false) Long parqueaderoId, @RequestParam(required = false) String estado) {
        return Pagina.respuesta(reservaService.findAll(parqueaderoId, estado, pagina.porId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<ReservaDTO> getById(@PathVariable Long id) {
        return ApiResponse.ok(reservaService.findById(id));
    }

    /** Reserva un punto para un rato. La del cliente nace PENDIENTE; si el punto ya está reservado en ese rato, 409. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReservaDTO> create(@Valid @RequestBody ReservaDTO dto) {
        return ApiResponse.ok(reservaService.save(dto));
    }

    /** Cambia una reserva. El cliente puede moverla o cancelarla, pero no confirmarla. */
    @PutMapping("/{id}")
    public ApiResponse<ReservaDTO> update(@PathVariable Long id, @Valid @RequestBody ReservaDTO dto) {
        return ApiResponse.ok(reservaService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        reservaService.delete(id);
    }
}
