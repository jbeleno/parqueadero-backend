package com.usco.parqueaderos_api.parking.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.parking.dto.NivelDTO;
import com.usco.parqueaderos_api.parking.dto.PuntoParqueoDTO;
import com.usco.parqueaderos_api.parking.dto.SeccionDTO;
import com.usco.parqueaderos_api.parking.dto.SubSeccionDTO;
import com.usco.parqueaderos_api.parking.service.NivelService;
import com.usco.parqueaderos_api.parking.service.PuntoParqueoService;
import com.usco.parqueaderos_api.parking.service.SeccionService;
import com.usco.parqueaderos_api.parking.service.SubSeccionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Estructura del parqueadero")
@RestController
@RequiredArgsConstructor
public class ParkingStructureController {

    private final NivelService nivelService;
    private final SeccionService seccionService;
    private final SubSeccionService subSeccionService;
    private final PuntoParqueoService puntoParqueoService;

    // ── Niveles ──────────────────────────────────────────────────────

    @GetMapping("/api/niveles")
    public ApiResponse<List<NivelDTO>> getAllNiveles() {
        return ApiResponse.ok(nivelService.findAll());
    }

    @GetMapping("/api/niveles/{id}")
    public ApiResponse<NivelDTO> getNivelById(@PathVariable Long id) {
        return ApiResponse.ok(nivelService.findById(id));
    }

    @GetMapping("/api/niveles/parqueadero/{parqueaderoId}")
    public ApiResponse<List<NivelDTO>> getNivelesByParqueadero(@PathVariable Long parqueaderoId) {
        return ApiResponse.ok(nivelService.findByParqueadero(parqueaderoId));
    }

    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @PostMapping("/api/niveles")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<NivelDTO> createNivel(@Valid @RequestBody NivelDTO dto) {
        return ApiResponse.ok(nivelService.save(dto));
    }

    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @PutMapping("/api/niveles/{id}")
    public ApiResponse<NivelDTO> updateNivel(@PathVariable Long id, @Valid @RequestBody NivelDTO dto) {
        return ApiResponse.ok(nivelService.update(id, dto));
    }

    @PatchMapping("/api/niveles/{id}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<String> archivarNivel(@PathVariable Long id) {
        nivelService.archivar(id);
        return ApiResponse.ok("Nivel archivado correctamente");
    }

    // ── Secciones ────────────────────────────────────────────────────

    @GetMapping("/api/secciones")
    public ApiResponse<List<SeccionDTO>> getAllSecciones() {
        return ApiResponse.ok(seccionService.findAll());
    }

    @GetMapping("/api/secciones/{id}")
    public ApiResponse<SeccionDTO> getSeccionById(@PathVariable Long id) {
        return ApiResponse.ok(seccionService.findById(id));
    }

    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @PostMapping("/api/secciones")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SeccionDTO> createSeccion(@Valid @RequestBody SeccionDTO dto) {
        return ApiResponse.ok(seccionService.save(dto));
    }

    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @PutMapping("/api/secciones/{id}")
    public ApiResponse<SeccionDTO> updateSeccion(@PathVariable Long id, @Valid @RequestBody SeccionDTO dto) {
        return ApiResponse.ok(seccionService.update(id, dto));
    }

    @PatchMapping("/api/secciones/{id}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<String> archivarSeccion(@PathVariable Long id) {
        seccionService.archivar(id);
        return ApiResponse.ok("Sección archivada correctamente");
    }

    // ── SubSecciones ─────────────────────────────────────────────────

    @GetMapping("/api/sub-secciones")
    public ApiResponse<List<SubSeccionDTO>> getAllSubSecciones() {
        return ApiResponse.ok(subSeccionService.findAll());
    }

    @GetMapping("/api/sub-secciones/{id}")
    public ApiResponse<SubSeccionDTO> getSubSeccionById(@PathVariable Long id) {
        return ApiResponse.ok(subSeccionService.findById(id));
    }

    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @PostMapping("/api/sub-secciones")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SubSeccionDTO> createSubSeccion(@Valid @RequestBody SubSeccionDTO dto) {
        return ApiResponse.ok(subSeccionService.save(dto));
    }

    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @PutMapping("/api/sub-secciones/{id}")
    public ApiResponse<SubSeccionDTO> updateSubSeccion(@PathVariable Long id, @Valid @RequestBody SubSeccionDTO dto) {
        return ApiResponse.ok(subSeccionService.update(id, dto));
    }

    @PatchMapping("/api/sub-secciones/{id}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<String> archivarSubSeccion(@PathVariable Long id) {
        subSeccionService.archivar(id);
        return ApiResponse.ok("Subsección archivada correctamente");
    }

    // ── Puntos de Parqueo ────────────────────────────────────────────

    @GetMapping("/api/puntos-parqueo")
    public ApiResponse<List<PuntoParqueoDTO>> getAllPuntosParqueo() {
        return ApiResponse.ok(puntoParqueoService.findAll());
    }

    @GetMapping("/api/puntos-parqueo/{id}")
    public ApiResponse<PuntoParqueoDTO> getPuntoParqueoById(@PathVariable Long id) {
        return ApiResponse.ok(puntoParqueoService.findById(id));
    }

    /**
     * Lista los puntos de parqueo de un parqueadero con su estado operativo
     * actual (free / occupied / reserved). Accesible para cualquier usuario
     * autenticado, pensado para que el frontend pinte el layout con estados
     * en tiempo real.
     */
    @GetMapping("/api/puntos-parqueo/parqueadero/{parqueaderoId}")
    public ApiResponse<List<PuntoParqueoDTO>> getPuntosByParqueadero(@PathVariable Long parqueaderoId) {
        return ApiResponse.ok(puntoParqueoService.findByParqueadero(parqueaderoId));
    }

    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @PostMapping("/api/puntos-parqueo")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PuntoParqueoDTO> createPuntoParqueo(@Valid @RequestBody PuntoParqueoDTO dto) {
        return ApiResponse.ok(puntoParqueoService.save(dto));
    }

    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @PutMapping("/api/puntos-parqueo/{id}")
    public ApiResponse<PuntoParqueoDTO> updatePuntoParqueo(@PathVariable Long id, @Valid @RequestBody PuntoParqueoDTO dto) {
        return ApiResponse.ok(puntoParqueoService.update(id, dto));
    }

    @PatchMapping("/api/puntos-parqueo/{id}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<String> archivarPuntoParqueo(@PathVariable Long id) {
        puntoParqueoService.archivar(id);
        return ApiResponse.ok("Punto de parqueo archivado correctamente");
    }
}
