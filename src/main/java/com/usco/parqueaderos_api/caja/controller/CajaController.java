package com.usco.parqueaderos_api.caja.controller;

import com.usco.parqueaderos_api.caja.dto.CajaDTO;
import com.usco.parqueaderos_api.caja.dto.MovimientoCajaDTO;
import com.usco.parqueaderos_api.caja.service.CajaService;
import com.usco.parqueaderos_api.caja.service.MovimientosCajaService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cajas")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('OPERARIO_CAJA','ADMIN_PARQUEADERO','ADMIN','SUPER_ADMIN')")
public class CajaController {

    private final CajaService service;
    private final MovimientosCajaService movimientos;

    @PostMapping("/abrir")
    public ResponseEntity<ApiResponse<CajaDTO>> abrir(@RequestBody AbrirRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.abrir(
                req.getParqueaderoId(), req.getFondoInicial(), req.getNombre(), req.getObservaciones())));
    }

    @PostMapping("/{id}/cerrar")
    public ResponseEntity<ApiResponse<CajaDTO>> cerrar(@PathVariable Long id,
                                                       @RequestBody CerrarRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(service.cerrar(id, req.getSaldoContado(), req.getObservaciones())));
    }

    @PostMapping("/{id}/retirar")
    @PreAuthorize("hasAnyRole('ADMIN_PARQUEADERO','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<MovimientoCajaDTO>> retirar(@PathVariable Long id,
                                                                   @RequestBody MontoMotivoRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(movimientos.retirar(id, req.getMonto(), req.getMotivo())));
    }

    @PostMapping("/{id}/depositar")
    @PreAuthorize("hasAnyRole('ADMIN_PARQUEADERO','ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<MovimientoCajaDTO>> depositar(@PathVariable Long id,
                                                                     @RequestBody MontoMotivoRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(movimientos.depositar(id, req.getMonto(), req.getMotivo())));
    }

    @PostMapping("/{id}/ajustar")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<MovimientoCajaDTO>> ajustar(@PathVariable Long id,
                                                                   @RequestBody MontoMotivoRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(movimientos.ajustar(id, req.getMonto(), req.getMotivo())));
    }

    @GetMapping("/mi-caja-abierta")
    public ResponseEntity<ApiResponse<CajaDTO>> miCajaAbierta() {
        return ResponseEntity.ok(ApiResponse.ok(service.miCajaAbierta().orElse(null)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CajaDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.findById(id)));
    }

    @GetMapping("/{id}/movimientos")
    public ResponseEntity<ApiResponse<List<MovimientoCajaDTO>>> movimientos(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.movimientos(id)));
    }

    @GetMapping("/parqueadero/{parqueaderoId}")
    public ResponseEntity<ApiResponse<List<CajaDTO>>> listarPorParqueadero(@PathVariable Long parqueaderoId) {
        return ResponseEntity.ok(ApiResponse.ok(service.listarPorParqueadero(parqueaderoId)));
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
