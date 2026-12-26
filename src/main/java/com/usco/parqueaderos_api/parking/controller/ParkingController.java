package com.usco.parqueaderos_api.parking.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.parking.configuracion.ParkingConfigService;
import com.usco.parqueaderos_api.parking.dto.BusquedaCercana;
import com.usco.parqueaderos_api.parking.dto.DisponibilidadDTO;
import com.usco.parqueaderos_api.parking.dto.EmpresaDTO;
import com.usco.parqueaderos_api.parking.dto.ParqueaderoCercanoDTO;
import com.usco.parqueaderos_api.parking.dto.ParqueaderoDTO;
import com.usco.parqueaderos_api.parking.dto.config.ParkingLotConfigDTO;
import com.usco.parqueaderos_api.parking.service.CercaniaService;
import com.usco.parqueaderos_api.parking.service.DisponibilidadService;
import com.usco.parqueaderos_api.parking.service.EmpresaService;
import com.usco.parqueaderos_api.parking.service.ParqueaderoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ParkingController {

    private final EmpresaService empresaService;
    private final ParqueaderoService parqueaderoService;
    private final ParkingConfigService parkingConfigService;
    private final DisponibilidadService disponibilidadService;
    private final CercaniaService cercaniaService;

    // ════════════════════════════════════════════════════════════════
    //  Empresas
    // ════════════════════════════════════════════════════════════════

    @GetMapping("/api/empresas")
    public ResponseEntity<ApiResponse<List<EmpresaDTO>>> getAllEmpresas() {
        return ResponseEntity.ok(ApiResponse.ok(empresaService.findAll()));
    }

    @GetMapping("/api/empresas/{id}")
    public ResponseEntity<ApiResponse<EmpresaDTO>> getEmpresaById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(empresaService.findById(id)));
    }

    @PostMapping("/api/empresas")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<EmpresaDTO>> createEmpresa(@Valid @RequestBody EmpresaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(empresaService.save(dto)));
    }

    @PutMapping("/api/empresas/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<EmpresaDTO>> updateEmpresa(@PathVariable Long id, @Valid @RequestBody EmpresaDTO dto) {
        return ResponseEntity.ok(ApiResponse.ok(empresaService.update(id, dto)));
    }

    /** Soft-delete: archiva la empresa (solo ADMIN/SUPER_ADMIN) */
    @PatchMapping("/api/empresas/{id}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<String>> archivarEmpresa(@PathVariable Long id) {
        empresaService.archivar(id);
        return ResponseEntity.ok(ApiResponse.ok("Empresa archivada correctamente"));
    }

    // ════════════════════════════════════════════════════════════════
    //  Parqueaderos (CRUD básico)
    // ════════════════════════════════════════════════════════════════

    @GetMapping("/api/parqueaderos")
    public ResponseEntity<ApiResponse<List<ParqueaderoDTO>>> getAllParqueaderos() {
        return ResponseEntity.ok(ApiResponse.ok(parqueaderoService.findAll()));
    }

    /**
     * Parqueaderos accesibles para CUALQUIER usuario autenticado (incluido USER).
     * Devuelve los activos que son publicos (empresa "Público") o de la empresa
     * del usuario. Pensado para que el cliente pueda crear reservas sin chocar
     * con el filtrado estricto multi-tenant de GET /api/parqueaderos.
     */
    @GetMapping("/api/parqueaderos/publicos")
    public ResponseEntity<ApiResponse<List<ParqueaderoDTO>>> getParqueaderosPublicos() {
        return ResponseEntity.ok(ApiResponse.ok(parqueaderoService.findPublicos()));
    }

    /** Hasta 50 parqueaderos activos alrededor de un punto, del más próximo al más lejano. */
    @GetMapping("/api/parqueaderos/cercanos")
    public ResponseEntity<ApiResponse<List<ParqueaderoCercanoDTO>>> getParqueaderosCercanos(
            @Valid @ParameterObject BusquedaCercana busqueda) {
        return ResponseEntity.ok(ApiResponse.ok(cercaniaService.buscar(busqueda)));
    }

    @GetMapping("/api/parqueaderos/{id}")
    public ResponseEntity<ApiResponse<ParqueaderoDTO>> getParqueaderoById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(parqueaderoService.findById(id)));
    }

    @PostMapping("/api/parqueaderos")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ParqueaderoDTO>> createParqueadero(@Valid @RequestBody ParqueaderoDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(parqueaderoService.save(dto)));
    }

    @PutMapping("/api/parqueaderos/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ResponseEntity<ApiResponse<ParqueaderoDTO>> updateParqueadero(@PathVariable Long id, @Valid @RequestBody ParqueaderoDTO dto) {
        return ResponseEntity.ok(ApiResponse.ok(parqueaderoService.update(id, dto)));
    }

    /** Disponibilidad en tiempo real del parqueadero */
    @GetMapping("/api/parqueaderos/{id}/disponibilidad")
    public ResponseEntity<ApiResponse<DisponibilidadDTO>> disponibilidad(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(disponibilidadService.calcular(id)));
    }

    /** Soft-delete: archiva el parqueadero con toda su configuración (solo ADMIN/SUPER_ADMIN) */
    @PatchMapping("/api/parqueaderos/{id}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<String>> archivarParqueadero(@PathVariable Long id) {
        parkingConfigService.archivarParqueadero(id);
        return ResponseEntity.ok(ApiResponse.ok("Parqueadero y toda su configuración archivados correctamente"));
    }

    // ════════════════════════════════════════════════════════════════
    //  Configuración completa (diseño del parqueadero)
    // ════════════════════════════════════════════════════════════════

    /** Guarda toda la configuración del parqueadero (pisos, secciones, subsecciones, puntos, caminos, camaras) */
    @PostMapping("/api/parqueaderos/configuracion")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ParkingLotConfigDTO>> saveConfig(
            @RequestBody ParkingLotConfigDTO configDTO) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(parkingConfigService.saveConfig(configDTO)));
    }

    /** Actualiza la configuración existente de un parqueadero */
    @PutMapping("/api/parqueaderos/{id}/configuracion")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ParkingLotConfigDTO>> updateConfig(
            @PathVariable Long id,
            @RequestBody ParkingLotConfigDTO configDTO) {
        // Asegurar que el id del path coincida con el DTO
        if (configDTO.getParkingLot() != null) {
            configDTO.getParkingLot().setId(id);
        }
        return ResponseEntity.ok(ApiResponse.ok(parkingConfigService.saveConfig(configDTO)));
    }

    /** Retorna la configuración completa del parqueadero para que el frontend lo dibuje */
    @GetMapping("/api/parqueaderos/{id}/configuracion")
    public ResponseEntity<ApiResponse<ParkingLotConfigDTO>> getConfig(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(parkingConfigService.getConfig(id)));
    }

    /**
     * Borra (soft-delete) toda la configuración interna del parqueadero
     * (niveles, secciones, subsecciones, puntos, caminos, camaras).
     * El parqueadero permanece activo y puede recibir una nueva configuración.
     *
     * Solo ADMIN/SUPER_ADMIN. Multi-tenant: la empresa debe coincidir.
     */
    @DeleteMapping("/api/parqueaderos/{id}/configuracion")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<String>> deleteConfig(@PathVariable Long id) {
        parkingConfigService.deleteConfig(id);
        return ResponseEntity.ok(ApiResponse.ok("Configuración del parqueadero eliminada. El parqueadero queda activo y puede recibir nueva configuración."));
    }

    /** Archiva un nivel específico y todos sus hijos (solo ADMIN/SUPER_ADMIN) */
    @PatchMapping("/api/parqueaderos/niveles/{nivelId}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<String>> archivarNivel(@PathVariable Long nivelId) {
        parkingConfigService.archivarNivel(nivelId);
        return ResponseEntity.ok(ApiResponse.ok("Nivel y su configuración archivados correctamente"));
    }
}

