package com.usco.parqueaderos_api.location.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.location.dto.CiudadDTO;
import com.usco.parqueaderos_api.location.dto.DepartamentoDTO;
import com.usco.parqueaderos_api.location.entity.Ciudad;
import com.usco.parqueaderos_api.location.entity.Departamento;
import com.usco.parqueaderos_api.location.entity.Pais;
import com.usco.parqueaderos_api.location.service.LocationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Ubicaciones")
@RestController
@RequiredArgsConstructor
public class LocationController {

    private static final String SUPER = "hasRole('SUPER_ADMIN')";

    private final LocationService locationService;

    // ---- Países ----
    @GetMapping("/api/paises")
    public ApiResponse<List<Pais>> getAllPaises() {
        return ApiResponse.ok(locationService.findAllPaises());
    }

    @GetMapping("/api/paises/{id}")
    public ApiResponse<Pais> getPaisById(@PathVariable Long id) {
        return ApiResponse.ok(locationService.findPaisById(id));
    }

    @PreAuthorize(SUPER)
    @PostMapping("/api/paises")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Pais> createPais(@RequestBody Pais pais) {
        return ApiResponse.ok(locationService.savePais(pais));
    }

    @PreAuthorize(SUPER)
    @PutMapping("/api/paises/{id}")
    public ApiResponse<Pais> updatePais(@PathVariable Long id, @RequestBody Pais pais) {
        return ApiResponse.ok(locationService.updatePais(id, pais));
    }

    @PreAuthorize(SUPER)
    @DeleteMapping("/api/paises/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePais(@PathVariable Long id) {
        locationService.deletePais(id);
    }

    // ---- Departamentos ----
    @GetMapping("/api/departamentos")
    public ApiResponse<List<DepartamentoDTO>> getAllDepartamentos() {
        return ApiResponse.ok(locationService.findAllDepartamentos());
    }

    @GetMapping("/api/departamentos/{id}")
    public ApiResponse<DepartamentoDTO> getDepartamentoById(@PathVariable Long id) {
        return ApiResponse.ok(locationService.findDepartamentoById(id));
    }

    @GetMapping("/api/departamentos/pais/{paisId}")
    public ApiResponse<List<DepartamentoDTO>> getDepartamentosByPais(@PathVariable Long paisId) {
        return ApiResponse.ok(locationService.findDepartamentosByPais(paisId));
    }

    @PreAuthorize(SUPER)
    @PostMapping("/api/departamentos")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DepartamentoDTO> createDepartamento(@RequestBody Departamento departamento) {
        return ApiResponse.ok(locationService.saveDepartamento(departamento));
    }

    @PreAuthorize(SUPER)
    @PutMapping("/api/departamentos/{id}")
    public ApiResponse<DepartamentoDTO> updateDepartamento(@PathVariable Long id, @RequestBody Departamento departamento) {
        return ApiResponse.ok(locationService.updateDepartamento(id, departamento));
    }

    @PreAuthorize(SUPER)
    @DeleteMapping("/api/departamentos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDepartamento(@PathVariable Long id) {
        locationService.deleteDepartamento(id);
    }

    // ---- Ciudades ----
    @GetMapping("/api/ciudades")
    public ApiResponse<List<CiudadDTO>> getAllCiudades() {
        return ApiResponse.ok(locationService.findAllCiudades());
    }

    @GetMapping("/api/ciudades/{id}")
    public ApiResponse<CiudadDTO> getCiudadById(@PathVariable Long id) {
        return ApiResponse.ok(locationService.findCiudadById(id));
    }

    @GetMapping("/api/ciudades/departamento/{departamentoId}")
    public ApiResponse<List<CiudadDTO>> getCiudadesByDepartamento(@PathVariable Long departamentoId) {
        return ApiResponse.ok(locationService.findCiudadesByDepartamento(departamentoId));
    }

    @PreAuthorize(SUPER)
    @PostMapping("/api/ciudades")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CiudadDTO> createCiudad(@RequestBody Ciudad ciudad) {
        return ApiResponse.ok(locationService.saveCiudad(ciudad));
    }

    @PreAuthorize(SUPER)
    @PutMapping("/api/ciudades/{id}")
    public ApiResponse<CiudadDTO> updateCiudad(@PathVariable Long id, @RequestBody Ciudad ciudad) {
        return ApiResponse.ok(locationService.updateCiudad(id, ciudad));
    }

    @PreAuthorize(SUPER)
    @DeleteMapping("/api/ciudades/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCiudad(@PathVariable Long id) {
        locationService.deleteCiudad(id);
    }
}
