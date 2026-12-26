package com.usco.parqueaderos_api.user.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.common.dto.Pagina;
import com.usco.parqueaderos_api.user.dto.PersonaDTO;
import com.usco.parqueaderos_api.user.dto.UsuarioDTO;
import com.usco.parqueaderos_api.user.service.PersonaService;
import com.usco.parqueaderos_api.user.service.UsuarioService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Personas y usuarios")
@RestController
@RequiredArgsConstructor
public class UserController {

    private final PersonaService personaService;
    private final UsuarioService usuarioService;

    /** Las personas que ve quien pregunta. */
    // ---- Personas ----
    @GetMapping("/api/personas")
    public ResponseEntity<ApiResponse<List<PersonaDTO>>> getAllPersonas(@ParameterObject Pagina pagina) {
        return Pagina.respuesta(personaService.findAll(pagina.porId()));
    }

    @GetMapping("/api/personas/{id}")
    public ApiResponse<PersonaDTO> getPersonaById(@PathVariable Long id) {
        return ApiResponse.ok(personaService.findById(id));
    }

    @PostMapping("/api/personas")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PersonaDTO> createPersona(@Valid @RequestBody PersonaDTO dto) {
        return ApiResponse.ok(personaService.save(dto));
    }

    @PutMapping("/api/personas/{id}")
    public ApiResponse<PersonaDTO> updatePersona(@PathVariable Long id, @Valid @RequestBody PersonaDTO dto) {
        return ApiResponse.ok(personaService.update(id, dto));
    }

    // ---- Usuarios ----
    @GetMapping("/api/usuarios")
    public ApiResponse<List<UsuarioDTO>> getAllUsuarios() {
        return ApiResponse.ok(usuarioService.findAll());
    }

    @GetMapping("/api/usuarios/{id}")
    public ApiResponse<UsuarioDTO> getUsuarioById(@PathVariable Long id) {
        return ApiResponse.ok(usuarioService.findById(id));
    }

    @PostMapping("/api/usuarios")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UsuarioDTO> createUsuario(@Valid @RequestBody UsuarioDTO dto) {
        return ApiResponse.ok(usuarioService.save(dto));
    }

    /** Cambia una cuenta. Para cambiar la contraseña propia hace falta passwordActual. */
    @PutMapping("/api/usuarios/{id}")
    public ApiResponse<UsuarioDTO> updateUsuario(@PathVariable Long id, @Valid @RequestBody UsuarioDTO dto) {
        return ApiResponse.ok(usuarioService.update(id, dto));
    }
}
