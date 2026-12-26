package com.usco.parqueaderos_api.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** De la cabecera {@code Authorization: Bearer …} a una sesión. La usan las peticiones HTTP y el WebSocket. */
@Service
@RequiredArgsConstructor
public class AutenticadorJwt {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsServiceImpl userDetailsService;

    /** Vacío si el token no vale, su cuenta ya no existe o está inactiva. */
    public Optional<Authentication> autenticar(String cabecera) {
        if (cabecera == null || !cabecera.startsWith(PREFIJO)) return Optional.empty();
        return jwtService.leer(cabecera.substring(PREFIJO.length())).flatMap(this::sesionDe);
    }

    private Optional<Authentication> sesionDe(JwtService.TokenLeido token) {
        UserDetails usuario;
        try {
            usuario = userDetailsService.loadUserByUsername(token.correo());
        } catch (UsernameNotFoundException e) {
            return Optional.empty();
        }
        if (!usuario.isEnabled()) return Optional.empty();
        var sesion = new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
        sesion.setDetails(token.detalles());
        return Optional.of(sesion);
    }
}
