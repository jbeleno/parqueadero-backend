package com.usco.parqueaderos_api.auth.service;

import com.usco.parqueaderos_api.auth.filter.JwtAuthDetails;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.user.entity.Persona;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Helper para acceder al usuario autenticado y su contexto de filtrado multi-tenant.
 *
 * Reglas:
 * - SUPER_ADMIN  -> ve todo (sin filtro)
 * - ADMIN        -> filtra por su empresa (requiere empresaId definido)
 * - USER         -> filtra por su propio usuarioId / personaId
 */
@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UsuarioRepository usuarioRepository;

    public boolean hayUsuario() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal());
    }

    @Transactional(readOnly = true)
    public Usuario getCurrent() {
        if (!hayUsuario()) throw new BusinessException("Usuario no autenticado");
        String correo = SecurityContextHolder.getContext().getAuthentication().getName();
        return usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new BusinessException("Usuario autenticado no existe en BD"));
    }

    @Transactional(readOnly = true)
    public Long getCurrentUserId() {
        return getCurrent().getId();
    }

    /**
     * Lee empresaId desde el JWT (Authentication.details). Si no esta
     * en el token (login antiguo o usuario sin empresa) cae al fallback
     * de leer de BD.
     */
    @Transactional(readOnly = true)
    public Optional<Long> getCurrentEmpresaId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getDetails() instanceof JwtAuthDetails details) {
            if (details.empresaId() != null) {
                return Optional.of(details.empresaId());
            }
        }
        // Fallback: query a BD si el token no trae el claim
        Usuario u = getCurrent();
        return Optional.ofNullable(u.getEmpresa()).map(e -> e.getId());
    }

    @Transactional(readOnly = true)
    public Long getCurrentPersonaId() {
        Persona persona = getCurrent().getPersona();
        if (persona == null) {
            throw new BusinessException("Usuario sin persona asociada");
        }
        return persona.getId();
    }

    public boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        String full = "ROLE_" + role;
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(full::equals);
    }

    public boolean isSuperAdmin() {
        return hasRole("SUPER_ADMIN");
    }

    public boolean isAdmin() {
        return hasRole("ADMIN");
    }

    public boolean isUser() {
        return hasRole("USER");
    }

    public boolean isAdminParqueadero() {
        return hasRole("ADMIN_PARQUEADERO");
    }

    public boolean isOperarioCaja() {
        return hasRole("OPERARIO_CAJA");
    }

    public boolean isPersonalParqueadero() {
        return !isSuperAdmin() && !isAdmin() && (isAdminParqueadero() || isOperarioCaja());
    }

    public boolean isSoloUsuario() {
        return !isSuperAdmin() && !isAdmin() && !isAdminParqueadero() && !isOperarioCaja();
    }

    /**
     * Lista de parqueaderoIds permitidos al usuario (desde JWT).
     * - SUPER_ADMIN / ADMIN: lista vacia (acceso global)
     * - ADMIN_PARQUEADERO / OPERARIO_CAJA: lista explicita del JWT
     * - USER: lista vacia (USER no esta asignado a parqueaderos)
     */
    public java.util.List<Long> getParqueaderoIds() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getDetails() instanceof JwtAuthDetails details) {
            return details.parqueaderoIds() != null ? details.parqueaderoIds() : java.util.List.of();
        }
        return java.util.List.of();
    }

    /**
     * Verifica que el usuario tenga acceso al parqueadero indicado.
     * - SUPER_ADMIN: pasa
     * - ADMIN: pasa si el parqueadero es de su empresa (no se valida aqui, usar requireEmpresa)
     * - ADMIN_PARQUEADERO / OPERARIO_CAJA: solo si parqueaderoId esta en su lista
     */
    public void requireParqueadero(Long parqueaderoId) {
        if (isSuperAdmin() || isAdmin()) return;
        if (isAdminParqueadero() || isOperarioCaja()) {
            if (!getParqueaderoIds().contains(parqueaderoId)) {
                throw new AccessDeniedException(
                        "No tienes acceso al parqueadero " + parqueaderoId);
            }
            return;
        }
        throw new AccessDeniedException("Sin rol con acceso a parqueaderos");
    }

    // ─── Validaciones de ownership ──────────────────────────────────────

    /**
     * Valida que el recurso pertenece a la empresa del usuario actual.
     * SUPER_ADMIN pasa siempre. ADMIN y USER deben coincidir empresa.
     */
    public void requireEmpresa(Long empresaIdRecurso) {
        if (isSuperAdmin()) return;
        Long miEmpresa = getCurrentEmpresaId().orElse(null);
        if (miEmpresa == null || !miEmpresa.equals(empresaIdRecurso)) {
            throw new AccessDeniedException("Recurso no pertenece a tu empresa");
        }
    }

    /**
     * Valida ownership tipo "el dueno o un admin de la empresa".
     * - SUPER_ADMIN: pasa
     * - ADMIN: pasa si empresaIdRecurso == su empresa
     * - USER: pasa si ownerUserId == su userId
     */
    public void requireOwnerOrAdminEmpresa(Long ownerUserId, Long empresaIdRecurso) {
        if (isSuperAdmin()) return;
        if (isAdmin()) {
            Long miEmpresa = getCurrentEmpresaId().orElse(null);
            if (miEmpresa == null || !miEmpresa.equals(empresaIdRecurso)) {
                throw new AccessDeniedException("Recurso no pertenece a tu empresa");
            }
            return;
        }
        // USER
        if (ownerUserId == null || !ownerUserId.equals(getCurrentUserId())) {
            throw new AccessDeniedException("Recurso no es tuyo");
        }
    }

    /**
     * Valida ownership por persona (vehiculos, facturas que pertenecen a una persona).
     * - SUPER_ADMIN/ADMIN: pasa siempre
     * - USER: pasa si personaIdRecurso == su personaId
     */
    public void requireOwnerOrAnyAdmin(Long personaIdRecurso) {
        if (isSuperAdmin() || isAdmin()) return;
        if (personaIdRecurso == null || !personaIdRecurso.equals(getCurrentPersonaId())) {
            throw new AccessDeniedException("Recurso no es tuyo");
        }
    }
}
