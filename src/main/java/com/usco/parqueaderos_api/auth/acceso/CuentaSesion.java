package com.usco.parqueaderos_api.auth.acceso;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Quien hace la petición, leído de la base una vez al autenticar: un cambio de rol, empresa o asignación vale desde la
 * siguiente petición, no cuando venza el token.
 */
public record CuentaSesion(Long id, String correo, String claveCifrada, boolean activa, Long personaId, Long empresaId,
                           Collection<? extends GrantedAuthority> permisos, List<Long> parqueaderoIds,
                           Instant claveCambiadaEn) implements UserDetails {

    /** La fecha de un token va en segundos enteros. El correo de una cuenta puede pasar a otra: por eso cuenta el id. */
    public boolean acepta(Long usuarioDelToken, Instant emitido) {
        return (usuarioDelToken == null || usuarioDelToken.equals(id))
                && (claveCambiadaEn == null || !emitido.isBefore(claveCambiadaEn.truncatedTo(ChronoUnit.SECONDS)));
    }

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
