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
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Parqueaderos")
@RestController
@RequiredArgsConstructor
public class ParkingController {

    private final EmpresaService empresaService;
    private final ParqueaderoService parqueaderoService;
    private final ParkingConfigService parkingConfigService;
    private final DisponibilidadService disponibilidadService;
    private final CercaniaService cercaniaService;

    @GetMapping("/api/empresas")
    public ApiResponse<List<EmpresaDTO>> getAllEmpresas() {
        return ApiResponse.ok(empresaService.findAll());
    }

    @GetMapping("/api/empresas/{id}")
    public ApiResponse<EmpresaDTO> getEmpresaById(@PathVariable Long id) {
        return ApiResponse.ok(empresaService.findById(id));
    }

    @PostMapping("/api/empresas")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<EmpresaDTO> createEmpresa(@Valid @RequestBody EmpresaDTO dto) {
        return ApiResponse.ok(empresaService.save(dto));
    }

    @PutMapping("/api/empresas/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<EmpresaDTO> updateEmpresa(@PathVariable Long id, @Valid @RequestBody EmpresaDTO dto) {
        return ApiResponse.ok(empresaService.update(id, dto));
    }

    /** Archiva una empresa: deja de salir en los listados, pero no se borra. */
    @PatchMapping("/api/empresas/{id}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<String> archivarEmpresa(@PathVariable Long id) {
        empresaService.archivar(id);
        return ApiResponse.ok("Empresa archivada correctamente");
    }

    @GetMapping("/api/parqueaderos")
    public ApiResponse<List<ParqueaderoDTO>> getAllParqueaderos() {
        return ApiResponse.ok(parqueaderoService.findAll());
    }

    /** Dónde puede reservar quien pregunta: los parqueaderos de la empresa «Público» y los de la suya. */
    @GetMapping("/api/parqueaderos/publicos")
    public ApiResponse<List<ParqueaderoDTO>> getParqueaderosPublicos() {
        return ApiResponse.ok(parqueaderoService.findPublicos());
    }

    /** Hasta 50 parqueaderos activos alrededor de un punto, del más próximo al más lejano, con sus puestos libres. */
    @GetMapping("/api/parqueaderos/cercanos")
    public ApiResponse<List<ParqueaderoCercanoDTO>> getParqueaderosCercanos(
            @Valid @ParameterObject BusquedaCercana busqueda) {
        return ApiResponse.ok(cercaniaService.buscar(busqueda));
    }

    @GetMapping("/api/parqueaderos/{id}")
    public ApiResponse<ParqueaderoDTO> getParqueaderoById(@PathVariable Long id) {
        return ApiResponse.ok(parqueaderoService.findById(id));
    }

    @PostMapping("/api/parqueaderos")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ParqueaderoDTO> createParqueadero(@Valid @RequestBody ParqueaderoDTO dto) {
        return ApiResponse.ok(parqueaderoService.save(dto));
    }

    @PutMapping("/api/parqueaderos/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<ParqueaderoDTO> updateParqueadero(@PathVariable Long id, @Valid @RequestBody ParqueaderoDTO dto) {
        return ApiResponse.ok(parqueaderoService.update(id, dto));
    }

    /** Cuántos puntos tiene, y cuántos están libres, ocupados y reservados ahora mismo. */
    @GetMapping("/api/parqueaderos/{id}/disponibilidad")
    public ApiResponse<DisponibilidadDTO> disponibilidad(@PathVariable Long id) {
        return ApiResponse.ok(disponibilidadService.calcular(id));
    }

    /** Archiva un parqueadero con toda su estructura. */
    @PatchMapping("/api/parqueaderos/{id}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<String> archivarParqueadero(@PathVariable Long id) {
        parkingConfigService.archivarParqueadero(id);
        return ApiResponse.ok("Parqueadero y toda su configuración archivados correctamente");
    }

    /** Crea o cambia un parqueadero con su plano entero: pisos, secciones, puntos, caminos y cámaras. */
    @PostMapping("/api/parqueaderos/configuracion")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ParkingLotConfigDTO> saveConfig(@RequestBody ParkingLotConfigDTO configDTO) {
        return ApiResponse.ok(parkingConfigService.saveConfig(configDTO));
    }

    /** Cambia el plano entero de un parqueadero. Lo que no venga en el plano se archiva. */
    @PutMapping("/api/parqueaderos/{id}/configuracion")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<ParkingLotConfigDTO> updateConfig(@PathVariable Long id, @RequestBody ParkingLotConfigDTO configDTO) {
        // Asegurar que el id del path coincida con el DTO
        if (configDTO.getParkingLot() != null) {
            configDTO.getParkingLot().setId(id);
        }
        return ApiResponse.ok(parkingConfigService.saveConfig(configDTO));
    }

    /** El plano entero de un parqueadero, para dibujarlo. */
    @GetMapping("/api/parqueaderos/{id}/configuracion")
    public ApiResponse<ParkingLotConfigDTO> getConfig(@PathVariable Long id) {
        return ApiResponse.ok(parkingConfigService.getConfig(id));
    }

    /** Archiva el plano entero. El parqueadero sigue activo y admite uno nuevo. */
    @DeleteMapping("/api/parqueaderos/{id}/configuracion")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<String> deleteConfig(@PathVariable Long id) {
        parkingConfigService.deleteConfig(id);
        return ApiResponse.ok("Configuración del parqueadero eliminada. El parqueadero queda activo y puede recibir nueva configuración.");
    }

    /** Archiva un piso con todo lo que tiene dentro. */
    @PatchMapping("/api/parqueaderos/niveles/{nivelId}/archivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<String> archivarNivel(@PathVariable Long nivelId) {
        parkingConfigService.archivarNivel(nivelId);
        return ApiResponse.ok("Nivel y su configuración archivados correctamente");
    }
}

