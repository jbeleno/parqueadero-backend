package com.usco.parqueaderos_api.auth.service;

import com.usco.parqueaderos_api.auth.acceso.CuentaSesion;
import com.usco.parqueaderos_api.auth.repository.UsuarioParqueaderoRepository;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private static final Set<String> PERSONAL = Set.of("ADMIN_PARQUEADERO", "OPERARIO_CAJA");

    private final UsuarioRepository usuarioRepository;
    private final UsuarioRolRepository usuarioRolRepository;
    private final UsuarioParqueaderoRepository asignaciones;

    @Override
    @Transactional(readOnly = true)
    public CuentaSesion loadUserByUsername(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + correo));
        List<String> roles = roles(usuario.getId());
        return new CuentaSesion(usuario.getId(), usuario.getCorreo(), usuario.getPasswordHash(), usuario.puedeEntrar(),
                usuario.getPersona() == null ? null : usuario.getPersona().getId(),
                usuario.getEmpresa() == null ? null : usuario.getEmpresa().getId(),
                roles.stream().map(rol -> new SimpleGrantedAuthority("ROLE_" + rol)).toList(),
                roles.stream().anyMatch(PERSONAL::contains)
                        ? asignaciones.findParqueaderoIdsByUsuario(usuario.getId()) : List.of(),
                usuario.getClaveCambiadaEn());
    }

    /** Sin ningún rol guardado, la cuenta es de cliente. */
    private List<String> roles(Long usuarioId) {
        List<String> roles = usuarioRolRepository.findByUsuarioId(usuarioId).stream()
                .map(asignado -> asignado.getRol().getNombre().toUpperCase()).toList();
        return roles.isEmpty() ? List.of("USER") : roles;
    }
}
