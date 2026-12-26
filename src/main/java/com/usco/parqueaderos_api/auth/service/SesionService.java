package com.usco.parqueaderos_api.auth.service;

import com.usco.parqueaderos_api.auth.dto.AuthRequest;
import com.usco.parqueaderos_api.auth.dto.AuthResponse;
import com.usco.parqueaderos_api.auth.dto.MeResponse;
import com.usco.parqueaderos_api.auth.dto.RefreshRequest;
import com.usco.parqueaderos_api.auth.entity.RefreshToken;
import com.usco.parqueaderos_api.auth.repository.UsuarioParqueaderoRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.parking.entity.Empresa;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Entrar, renovar y salir. */
@Service
@RequiredArgsConstructor
public class SesionService {

    private static final String CUENTA_INACTIVA = "Tu cuenta está inactiva. Contacta al administrador.";

    private final UsuarioRepository usuarioRepository;
    private final UsuarioRolRepository usuarioRolRepository;
    private final UsuarioParqueaderoRepository usuarioParqueaderoRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final UserDetailsServiceImpl userDetailsService;
    private final AuthenticationManager authenticationManager;

    @Value("${app.security.max-intentos-fallidos:5}")
    private int maxIntentosFallidos;

    @Value("${app.security.bloqueo-minutos:30}")
    private int bloqueoMinutos;

    @Transactional(noRollbackFor = {BadCredentialsException.class, BusinessException.class})
    public AuthResponse login(AuthRequest request) {
        Usuario usuario = usuarioRepository.findByCorreoParaIntento(request.getCorreo())
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));

        if (usuario.getBloqueadoHasta() != null && LocalDateTime.now().isBefore(usuario.getBloqueadoHasta())) {
            throw new BusinessException("Cuenta bloqueada temporalmente. Intenta de nuevo más tarde.");
        }
        if (!usuario.getConfirmado()) {
            throw new BusinessException("Debes confirmar tu cuenta antes de iniciar sesión.");
        }
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getCorreo(), request.getPassword()));
        } catch (DisabledException e) {
            throw new BusinessException(CUENTA_INACTIVA);
        } catch (AuthenticationException e) {
            throw intentoFallido(usuario);
        }
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        return abrir(usuario);
    }

    private RuntimeException intentoFallido(Usuario usuario) {
        usuario.setIntentosFallidos(usuario.getIntentosFallidos() + 1);
        if (usuario.getIntentosFallidos() < maxIntentosFallidos) {
            return new BadCredentialsException("Credenciales inválidas");
        }
        usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(bloqueoMinutos));
        return new BusinessException("Demasiados intentos fallidos. Cuenta bloqueada por " + bloqueoMinutos + " minutos.");
    }

    /** Cada renovación gasta el token recibido y entrega otro. */
    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        RefreshToken gastado = refreshTokenService.verificarRefreshToken(request.getRefreshToken());
        if (!gastado.getUsuario().puedeEntrar()) {
            throw new BusinessException(CUENTA_INACTIVA);
        }
        refreshTokenService.revocarToken(gastado);
        return abrir(gastado.getUsuario());
    }

    @Transactional
    public void logout(RefreshRequest request) {
        RefreshToken token = refreshTokenService.verificarRefreshToken(request.getRefreshToken());
        refreshTokenService.revocarTokensDeUsuario(token.getUsuario().getId());
    }

    @Transactional(readOnly = true)
    public MeResponse me(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", 0L));
        Empresa empresa = usuario.getEmpresa();
        return MeResponse.builder()
                .id(usuario.getId())
                .correo(usuario.getCorreo())
                .nombreCompleto(usuario.getPersona().nombreCompleto())
                .roles(usuarioRolRepository.findByUsuarioId(usuario.getId()).stream()
                        .map(asignado -> asignado.getRol().getNombre()).toList())
                .confirmado(usuario.getConfirmado())
                .fechaCreacion(usuario.getFechaCreacion())
                .empresaId(empresa == null ? null : empresa.getId())
                .empresaNombre(empresa == null ? null : empresa.getNombre())
                .build();
    }

    private AuthResponse abrir(Usuario usuario) {
        UserDetails cuenta = userDetailsService.loadUserByUsername(usuario.getCorreo());
        Empresa empresa = usuario.getEmpresa();
        Long empresaId = empresa == null ? null : empresa.getId();
        List<Long> parqueaderos = usuarioParqueaderoRepository.findParqueaderoIdsByUsuario(usuario.getId());
        return AuthResponse.builder()
                .accessToken(jwtService.generateToken(cuenta, empresaId, parqueaderos))
                .refreshToken(refreshTokenService.crearRefreshToken(usuario).getToken())
                .correo(usuario.getCorreo())
                .nombreCompleto(usuario.getPersona().nombreCompleto())
                .roles(cuenta.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList())
                .tipo("Bearer")
                .expiresIn(jwtService.getAccessExpirationMs() / 1000)
                .empresaId(empresaId)
                .empresaNombre(empresa == null ? null : empresa.getNombre())
                .build();
    }
}
