package com.usco.parqueaderos_api.caja.controller;

import com.usco.parqueaderos_api.caja.dto.CajaDTO;
import com.usco.parqueaderos_api.caja.dto.MovimientoCajaDTO;
import com.usco.parqueaderos_api.caja.service.CajaService;
import com.usco.parqueaderos_api.caja.service.MovimientosCajaService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Caja")
@RestController
@RequestMapping("/api/cajas")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('OPERARIO_CAJA','ADMIN_PARQUEADERO','ADMIN','SUPER_ADMIN')")
public class CajaController {

    private final CajaService service;
    private final MovimientosCajaService movimientos;

    /** Abre el turno de quien pregunta. Cada persona tiene una sola caja abierta. */
    @PostMapping("/abrir")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CajaDTO> abrir(@RequestBody AbrirRequest req) {
        return ApiResponse.ok(service.abrir(
                req.getParqueaderoId(), req.getFondoInicial(), req.getNombre(), req.getObservaciones()));
    }

    /** Cierra el turno con lo contado: queda escrita la diferencia con lo calculado. */
    @PostMapping("/{id}/cerrar")
    public ApiResponse<CajaDTO> cerrar(@PathVariable Long id, @RequestBody CerrarRequest req) {
        return ApiResponse.ok(service.cerrar(id, req.getSaldoContado(), req.getObservaciones()));
    }

    /** Saca efectivo de una caja abierta. */
    @PostMapping("/{id}/retirar")
    @PreAuthorize("hasAnyRole('ADMIN_PARQUEADERO','ADMIN','SUPER_ADMIN')")
    public ApiResponse<MovimientoCajaDTO> retirar(@PathVariable Long id, @RequestBody MontoMotivoRequest req) {
        return ApiResponse.ok(movimientos.retirar(id, req.getMonto(), req.getMotivo()));
    }

    /** Mete efectivo en una caja abierta. */
    @PostMapping("/{id}/depositar")
    @PreAuthorize("hasAnyRole('ADMIN_PARQUEADERO','ADMIN','SUPER_ADMIN')")
    public ApiResponse<MovimientoCajaDTO> depositar(@PathVariable Long id, @RequestBody MontoMotivoRequest req) {
        return ApiResponse.ok(movimientos.depositar(id, req.getMonto(), req.getMotivo()));
    }

    /** Corrige el saldo a favor o en contra, también con la caja cerrada. Solo SUPER_ADMIN. */
    @PostMapping("/{id}/ajustar")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<MovimientoCajaDTO> ajustar(@PathVariable Long id, @RequestBody MontoMotivoRequest req) {
        return ApiResponse.ok(movimientos.ajustar(id, req.getMonto(), req.getMotivo()));
    }

    /** La caja abierta de quien pregunta, o nada. */
    @GetMapping("/mi-caja-abierta")
    public ApiResponse<CajaDTO> miCajaAbierta() {
        return ApiResponse.ok(service.miCajaAbierta().orElse(null));
    }

    @GetMapping("/{id}")
    public ApiResponse<CajaDTO> getById(@PathVariable Long id) {
        return ApiResponse.ok(service.findById(id));
    }

    @GetMapping("/{id}/movimientos")
    public ApiResponse<List<MovimientoCajaDTO>> movimientos(@PathVariable Long id) {
        return ApiResponse.ok(service.movimientos(id));
    }

    @GetMapping("/parqueadero/{parqueaderoId}")
    public ApiResponse<List<CajaDTO>> listarPorParqueadero(@PathVariable Long parqueaderoId) {
        return ApiResponse.ok(service.listarPorParqueadero(parqueaderoId));
    }

    @Data public static class AbrirRequest {
        private Long parqueaderoId;
        private Double fondoInicial;
        private String nombre;
        private String observaciones;
    }
    @Data public static class CerrarRequest {
        private Double saldoContado;
        private String observaciones;
    }
    @Data public static class MontoMotivoRequest {
        private Double monto;
        private String motivo;
    }
}
