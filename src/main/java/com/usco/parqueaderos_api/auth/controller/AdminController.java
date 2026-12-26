package com.usco.parqueaderos_api.auth.controller;

import com.usco.parqueaderos_api.auth.dto.AsignarRolRequest;
import com.usco.parqueaderos_api.auth.dto.UsuarioAdminDTO;
import com.usco.parqueaderos_api.auth.service.AdminService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Cuentas (administración)")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
public class AdminController {

    private final AdminService adminService;

    /** Las cuentas, por páginas. ADMIN ve las de su empresa. */
    @GetMapping("/usuarios")
    public ApiResponse<Page<UsuarioAdminDTO>> listarUsuarios(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy) {
        Page<UsuarioAdminDTO> result = adminService.listarUsuarios(
                PageRequest.of(page, size, Sort.by(sortBy)));
        return ApiResponse.ok(result, "Usuarios listados");
    }

    /** Los roles de una cuenta. */
    @GetMapping("/usuarios/{id}/roles")
    public ApiResponse<List<String>> getRoles(@PathVariable Long id) {
        return ApiResponse.ok(adminService.getRoles(id), "Roles del usuario");
    }

    /** Da un rol a una cuenta. Solo SUPER_ADMIN. */
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/usuarios/{id}/roles")
    public ApiResponse<String> asignarRol(@PathVariable Long id, @Valid @RequestBody AsignarRolRequest request) {
        return ApiResponse.ok(adminService.asignarRol(id, request), "Rol asignado");
    }

    /** Quita un rol a una cuenta. Solo SUPER_ADMIN. */
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @DeleteMapping("/usuarios/{id}/roles/{rolId}")
    public ApiResponse<String> quitarRol(@PathVariable Long id, @PathVariable Long rolId) {
        return ApiResponse.ok(adminService.quitarRol(id, rolId), "Rol removido");
    }

    /** Confirma una cuenta sin el PIN del correo. Solo SUPER_ADMIN. */
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PutMapping("/usuarios/{id}/confirmar")
    public ApiResponse<String> confirmarCuenta(@PathVariable Long id) {
        return ApiResponse.ok(adminService.confirmarCuenta(id), "Cuenta confirmada");
    }

    /** Cambia el estado de una cuenta: con uno distinto de ACTIVO no puede entrar. Solo SUPER_ADMIN. */
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PutMapping("/usuarios/{id}/estado")
    public ApiResponse<String> cambiarEstado(@PathVariable Long id, @RequestParam Long estadoId) {
        return ApiResponse.ok(adminService.cambiarEstadoUsuario(id, estadoId), "Estado actualizado");
    }
}
