package com.usco.parqueaderos_api.auth.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.auth.dto.AsignarRolRequest;
import com.usco.parqueaderos_api.auth.dto.UsuarioAdminDTO;
import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.catalog.entity.Rol;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.catalog.repository.RolRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.user.entity.UsuarioRol;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Roles, estado y confirmación de las cuentas. */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioRolRepository usuarioRolRepository;
    private final RolRepository rolRepository;
    private final EstadoRepository estadoRepository;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public Page<UsuarioAdminDTO> listarUsuarios(Pageable pagina) {
        Page<Usuario> usuarios = acceso.alcance() == Alcance.TODO
                ? usuarioRepository.findAll(pagina)
                : usuarioRepository.findByEmpresaId(acceso.miEmpresaId(), pagina);
        Map<Long, List<String>> roles = usuarioRolRepository
                .findByUsuarioIdIn(usuarios.map(Usuario::getId).toList()).stream()
                .collect(Collectors.groupingBy(asignado -> asignado.getUsuario().getId(),
                        Collectors.mapping(asignado -> asignado.getRol().getNombre(), Collectors.toList())));
        return usuarios.map(u -> toDTO(u, roles.getOrDefault(u.getId(), List.of())));
    }

    @Transactional(readOnly = true)
    public List<String> getRoles(Long usuarioId) {
        usuarioRepository.findById(usuarioId).ifPresent(acceso::exigirCuenta);
        return usuarioRolRepository.findByUsuarioId(usuarioId).stream()
                .map(asignado -> asignado.getRol().getNombre()).toList();
    }

    @Transactional
    public String asignarRol(Long usuarioId, AsignarRolRequest request) {
        Usuario usuario = porId(usuarioRepository, "Usuario", usuarioId);
        Rol rol = porId(rolRepository, "Rol", request.getRolId());
        if (asignacion(usuarioId, rol.getId()).isPresent()) {
            throw new BusinessException("El usuario ya tiene asignado el rol: " + rol.getNombre());
        }
        UsuarioRol asignado = new UsuarioRol();
        asignado.setUsuario(usuario);
        asignado.setRol(rol);
        usuarioRolRepository.save(asignado);
        return "Rol '" + rol.getNombre() + "' asignado correctamente.";
    }

    @Transactional
    public String quitarRol(Long usuarioId, Long rolId) {
        usuarioRolRepository.delete(asignacion(usuarioId, rolId)
                .orElseThrow(() -> new BusinessException("El usuario no tiene asignado ese rol")));
        return "Rol removido correctamente.";
    }

    @Transactional
    public String cambiarEstadoUsuario(Long usuarioId, Long estadoId) {
        Usuario usuario = porId(usuarioRepository, "Usuario", usuarioId);
        Estado estado = porId(estadoRepository, "Estado", estadoId);
        usuario.setEstado(estado);
        return "Estado del usuario actualizado a: " + estado.getNombre();
    }

    /** Sin PIN, para quien no recibe el correo. */
    @Transactional
    public String confirmarCuenta(Long usuarioId) {
        Usuario usuario = porId(usuarioRepository, "Usuario", usuarioId);
        if (usuario.getConfirmado()) {
            throw new BusinessException("La cuenta ya esta confirmada");
        }
        usuario.setConfirmado(true);
        usuario.setPinCodigo(null);
        usuario.setPinExpiracion(null);
        return "Cuenta de " + usuario.getCorreo() + " confirmada correctamente.";
    }

    private Optional<UsuarioRol> asignacion(Long usuarioId, Long rolId) {
        return usuarioRolRepository.findByUsuarioId(usuarioId).stream()
                .filter(asignado -> asignado.getRol().getId().equals(rolId)).findFirst();
    }

    private static UsuarioAdminDTO toDTO(Usuario usuario, List<String> roles) {
        return UsuarioAdminDTO.builder()
                .id(usuario.getId())
                .correo(usuario.getCorreo())
                .nombreCompleto(usuario.getPersona().nombreCompleto())
                .numeroDocumento(usuario.getPersona().getNumeroDocumento())
                .confirmado(usuario.getConfirmado())
                .estadoNombre(usuario.getEstado().getNombre())
                .roles(roles)
                .fechaCreacion(usuario.getFechaCreacion())
                .build();
    }
}
