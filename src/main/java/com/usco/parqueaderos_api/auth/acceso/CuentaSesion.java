package com.usco.parqueaderos_api.auth.acceso;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Quien hace la petición, leído de la base una vez al autenticar: un cambio de rol, empresa o asignación vale desde la
 * siguiente petición, no cuando venza el token.
 */
public record CuentaSesion(Long id, String correo, String claveCifrada, boolean activa, Long personaId, Long empresaId,
                           Collection<? extends GrantedAuthority> permisos, List<Long> parqueaderoIds) implements UserDetails {

    @Override
    public String getUsername() {
        return correo;
    }

    @Override
    public String getPassword() {
        return claveCifrada;
    }

    @Override
    public boolean isEnabled() {
        return activa;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return permisos;
    }

    boolean tieneRol(String rol) {
        return permisos.stream().anyMatch(permiso -> ("ROLE_" + rol).equals(permiso.getAuthority()));
    }

    @Override
    public String toString() {
        return "CuentaSesion[id=" + id + "]";
    }
}
