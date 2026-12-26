package com.usco.parqueaderos_api.auth.service;

import com.usco.parqueaderos_api.auth.dto.PinRequest;
import com.usco.parqueaderos_api.auth.dto.RegistroRequest;
import com.usco.parqueaderos_api.auth.dto.VerificarPinRequest;
import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.catalog.entity.Rol;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.catalog.repository.RolRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.service.EmailService;
import com.usco.parqueaderos_api.parking.entity.Empresa;
import com.usco.parqueaderos_api.parking.repository.EmpresaRepository;
import com.usco.parqueaderos_api.user.entity.Persona;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.user.entity.UsuarioRol;
import com.usco.parqueaderos_api.user.repository.PersonaRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Alta de una cuenta de cliente y su confirmación por correo. */
@Service
@RequiredArgsConstructor
public class RegistroService {

    private final UsuarioRepository usuarioRepository;
    private final PersonaRepository personaRepository;
    private final UsuarioRolRepository usuarioRolRepository;
    private final RolRepository rolRepository;
    private final EstadoRepository estadoRepository;
    private final EmpresaRepository empresaRepository;
    private final PinService pinService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Transactional
    public String registro(RegistroRequest request) {
        if (usuarioRepository.existsByCorreoIgnoreCase(request.getCorreo())) {
            throw new BusinessException("El correo ya está registrado");
        }
        Persona.exigirDocumentoPermitido(request.getNumeroDocumento());
        if (personaRepository.existsByNumeroDocumento(request.getNumeroDocumento())) {
            throw new BusinessException("El número de documento ya está registrado");
        }
        Estado activo = estadoActivo();

        Usuario usuario = new Usuario();
        usuario.setCorreo(request.getCorreo());
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setEstado(activo);
        usuario.setPersona(personaRepository.save(persona(request)));
        usuario.setEmpresa(request.getEmpresaId() == null ? empresaPorDefecto(activo)
                : porId(empresaRepository, "Empresa", request.getEmpresaId()));
        usuario.setConfirmado(false);
        usuario.setIntentosFallidos(0);
        usuario.setFechaCreacion(LocalDateTime.now());
        usuarioRepository.save(usuario);

        UsuarioRol cliente = new UsuarioRol();
        cliente.setUsuario(usuario);
        cliente.setRol(rolCliente(activo));
        usuarioRolRepository.save(cliente);

        enviarPin(usuario);
        return "Cuenta creada. Revisa tu correo para confirmar tu cuenta.";
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public String confirmarCuenta(VerificarPinRequest request) {
        Usuario usuario = usuarioRepository.findByCorreoParaIntento(request.getCorreo())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", 0L));
        if (usuario.getConfirmado()) {
            return "La cuenta ya estaba confirmada.";
        }
        pinService.exigirPin(usuario, request.getPin());
        usuario.setConfirmado(true);
        pinService.limpiarPin(usuario);
        return "Cuenta confirmada exitosamente.";
    }

    @Transactional
    public String reenviarConfirmacion(PinRequest request) {
        Usuario usuario = usuarioRepository.findPorCorreo(request.getCorreo())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", 0L));
        if (usuario.getConfirmado()) {
            throw new BusinessException("La cuenta ya está confirmada.");
        }
        enviarPin(usuario);
        return "Se reenvió el PIN de confirmación al correo registrado.";
    }

    private void enviarPin(Usuario usuario) {
        emailService.enviarConfirmacionCuenta(usuario.getCorreo(), usuario.getPersona().nombreCompleto(),
                pinService.guardarPin(usuario));
    }

    private static Persona persona(RegistroRequest request) {
        Persona persona = new Persona();
        persona.setNombre(request.getNombre());
        persona.setApellido(request.getApellido());
        persona.setTelefono(request.getTelefono());
        persona.setTipoDocumento(request.getTipoDocumento());
        persona.setNumeroDocumento(request.getNumeroDocumento());
        return persona;
    }

    private Estado estadoActivo() {
        return estadoRepository.findByNombreIgnoreCase("ACTIVO").orElseGet(() -> {
            Estado estado = new Estado();
            estado.setNombre("ACTIVO");
            estado.setDescripcion("Estado activo");
            return estadoRepository.save(estado);
        });
    }

    private Empresa empresaPorDefecto(Estado activo) {
        return empresaRepository.findFirstByNombreIgnoreCaseOrderById(Empresa.PUBLICA).orElseGet(() -> {
            Empresa empresa = new Empresa();
            empresa.setNombre(Empresa.PUBLICA);
            empresa.setDescripcion("Empresa por defecto para usuarios sin afiliación específica");
            empresa.setEstado(activo);
            return empresaRepository.crear(empresa);
        });
    }

    private Rol rolCliente(Estado activo) {
        return rolRepository.findByNombreIgnoreCase("USER").orElseGet(() -> {
            Rol rol = new Rol();
            rol.setNombre("USER");
            rol.setDescripcion("Usuario estándar");
            rol.setEstado(activo);
            return rolRepository.save(rol);
        });
    }
}
