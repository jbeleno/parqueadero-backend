package com.usco.parqueaderos_api.user.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.auth.service.ContrasenaService;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.DuplicateResourceException;
import com.usco.parqueaderos_api.parking.repository.EmpresaRepository;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import com.usco.parqueaderos_api.user.dto.UsuarioDTO;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.user.repository.PersonaRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.opcional;
import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioRolRepository usuarioRolRepository;
    private final PersonaRepository personaRepository;
    private final TicketRepository ticketRepository;
    private final EstadoRepository estadoRepository;
    private final EmpresaRepository empresaRepository;
    private final PasswordEncoder passwordEncoder;
    private final ContrasenaService contrasenas;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<UsuarioDTO> findAll() {
        List<Usuario> usuarios = switch (acceso.alcance()) {
            case TODO -> usuarioRepository.findAll(Sort.by("id"));
            case EMPRESA -> usuarioRepository.findByEmpresaId(acceso.miEmpresaId());
            case PARQUEADEROS, PROPIO -> List.of(porId(usuarioRepository, "Usuario", acceso.miUsuarioId()));
        };
        return usuarios.stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDTO findById(Long id) {
        return toDTO(accesible(id));
    }

    @Transactional
    public UsuarioDTO save(UsuarioDTO dto) {
        exigirCorreoLibre(dto.getCorreo());
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new BusinessException("La password es obligatoria al crear un usuario");
        }
        if (acceso.alcance() != Alcance.TODO) {
            if (dto.getEmpresaId() == null) dto.setEmpresaId(acceso.miEmpresaId());
            acceso.exigirEmpresa(dto.getEmpresaId());
        }
        exigirPersonaLibre(dto.getPersonaId());

        Usuario usuario = new Usuario();
        usuario.setCorreo(dto.getCorreo());
        usuario.setPersona(porId(personaRepository, "Persona", dto.getPersonaId()));
        usuario.setEstado(porId(estadoRepository, "Estado", dto.getEstadoId()));
        usuario.setEmpresa(opcional(empresaRepository, "Empresa", dto.getEmpresaId()));
        usuario.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        usuario.setFechaCreacion(LocalDateTime.now());
        usuario.setConfirmado(dto.getConfirmado() == null || dto.getConfirmado());
        usuario.setIntentosFallidos(0);
        return toDTO(usuarioRepository.save(usuario));
    }

    @Transactional
    @CacheEvict(value = UsuarioNombreResolver.CACHE, key = "#id")
    public UsuarioDTO update(Long id, UsuarioDTO dto) {
        Usuario usuario = accesible(id);
        exigirCambiosPermitidos(usuario, dto);

        if (!usuario.getCorreo().equalsIgnoreCase(dto.getCorreo())) exigirCorreoLibre(dto.getCorreo());
        usuario.setCorreo(dto.getCorreo());
        if (dto.getPersonaId() != null) usuario.setPersona(porId(personaRepository, "Persona", dto.getPersonaId()));
        if (dto.getEstadoId() != null) usuario.setEstado(porId(estadoRepository, "Estado", dto.getEstadoId()));
        if (dto.getEmpresaId() != null) usuario.setEmpresa(porId(empresaRepository, "Empresa", dto.getEmpresaId()));
        if (dto.getConfirmado() != null) usuario.setConfirmado(dto.getConfirmado());
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            if (id.equals(acceso.miUsuarioId())) contrasenas.exigirActual(usuario, dto.getPasswordActual());
            contrasenas.poner(usuario, dto.getPassword());
        }
        return toDTO(usuarioRepository.save(usuario));
    }

    private Usuario accesible(Long id) {
        Usuario usuario = porId(usuarioRepository, "Usuario", id);
        acceso.exigirCuenta(usuario);
        return usuario;
    }

    private void exigirCorreoLibre(String correo) {
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new DuplicateResourceException("Ya existe un usuario con el correo: " + correo);
        }
    }

    private void exigirCambiosPermitidos(Usuario usuario, UsuarioDTO dto) {
        if (acceso.alcance() == Alcance.TODO) return;
        if (cambia(dto.getEmpresaId(), usuario.getEmpresa() == null ? null : usuario.getEmpresa().getId())) {
            throw new AccessDeniedException("Solo SUPER_ADMIN cambia la empresa de una cuenta");
        }
        boolean cambiaPersona = cambia(dto.getPersonaId(), usuario.getPersona().getId());
        if (acceso.alcance() == Alcance.EMPRESA) {
            if (usuarioRolRepository.existsByUsuarioIdAndRolNombreIgnoreCase(usuario.getId(), "SUPER_ADMIN")) {
                throw new AccessDeniedException("Un ADMIN no edita la cuenta de un SUPER_ADMIN");
            }
            if (cambiaPersona) exigirPersonaLibre(dto.getPersonaId());
        } else if (cambiaPersona || cambia(dto.getEstadoId(), usuario.getEstado().getId())
                || cambia(dto.getConfirmado(), usuario.getConfirmado())) {
            throw new AccessDeniedException("Nadie cambia su propia persona, estado ni confirmacion");
        }
    }

    /** Una cuenta ve lo que es de su persona: un ADMIN no la abre para quien es cliente de otra empresa. */
    private void exigirPersonaLibre(Long personaId) {
        if (acceso.alcance() != Alcance.TODO
                && (usuarioRepository.tieneCuentaFuera(personaId, acceso.miEmpresaId())
                || ticketRepository.existsByVehiculoPersonaIdAndParqueaderoEmpresaIdNot(personaId, acceso.miEmpresaId()))) {
            throw new AccessDeniedException("La persona es de otra empresa");
        }
    }

    private static boolean cambia(Object pedido, Object actual) {
        return pedido != null && !pedido.equals(actual);
    }

    private UsuarioDTO toDTO(Usuario usuario) {
        UsuarioDTO dto = new UsuarioDTO();
        dto.setId(usuario.getId());
        dto.setCorreo(usuario.getCorreo());
        dto.setFechaCreacion(usuario.getFechaCreacion());
        dto.setConfirmado(usuario.getConfirmado());
        dto.setPersonaId(usuario.getPersona().getId());
        dto.setPersonaNombre(usuario.getPersona().nombreCompleto());
        dto.setPersonaDocumento(usuario.getPersona().getNumeroDocumento());
        dto.setEstadoId(usuario.getEstado().getId());
        dto.setEstadoNombre(usuario.getEstado().getNombre());
        if (usuario.getEmpresa() != null) {
            dto.setEmpresaId(usuario.getEmpresa().getId());
            dto.setEmpresaNombre(usuario.getEmpresa().getNombre());
        }
        return dto;
    }
}
