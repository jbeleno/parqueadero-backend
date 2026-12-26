package com.usco.parqueaderos_api.auth.service;

import com.usco.parqueaderos_api.audit.service.AuditService;
import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.auth.entity.UsuarioParqueadero;
import com.usco.parqueaderos_api.auth.repository.UsuarioParqueaderoRepository;
import com.usco.parqueaderos_api.catalog.entity.Rol;
import com.usco.parqueaderos_api.catalog.repository.RolRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.validation.MotivoValidator;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Quién trabaja en qué parqueadero y con qué rol. */
@Slf4j
@Service
@RequiredArgsConstructor
public class UsuarioParqueaderoService {

    private static final Set<String> ROLES_ASIGNABLES = Set.of("ADMIN_PARQUEADERO", "OPERARIO_CAJA");

    private final UsuarioParqueaderoRepository repository;
    private final UsuarioRepository usuarioRepository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final RolRepository rolRepository;
    private final ControlAcceso acceso;
    private final AuditService audit;

    /** Repetirla reactiva la asignación que estuviera quitada. */
    @Transactional
    public UsuarioParqueadero asignar(Long usuarioId, Long parqueaderoId, Long rolId) {
        Usuario usuario = porId(usuarioRepository, "Usuario", usuarioId);
        Parqueadero parqueadero = porId(parqueaderoRepository, "Parqueadero", parqueaderoId);
        Rol rol = porId(rolRepository, "Rol", rolId);
        if (!ROLES_ASIGNABLES.contains(rol.getNombre())) {
            throw new BusinessException("Rol no asignable a parqueadero: " + rol.getNombre(), "ERR_ROL_NO_ASIGNABLE");
        }
        exigirPuedeAsignar(parqueadero, rol);

        UsuarioParqueadero asignacion = repository
                .findById(new UsuarioParqueadero.PK(usuarioId, parqueaderoId, rolId))
                .orElseGet(() -> nueva(usuario, parqueadero, rol));
        asignacion.setActivo(true);
        asignacion.setMotivoDesasignacion(null);
        asignacion.setDesasignadoEn(null);
        repository.save(asignacion);

        audit.log("usuario_parqueadero", null, "ASIGNAR", null, datos(usuarioId, parqueadero, rol),
                parqueadero.getEmpresa().getId());
        log.info("Asignacion: usuario={} parqueadero={} rol={} por={}",
                usuarioId, parqueaderoId, rol.getNombre(), acceso.miUsuarioId());
        return asignacion;
    }

    @Transactional
    public void desasignar(Long usuarioId, Long parqueaderoId, Long rolId, String motivo) {
        Parqueadero parqueadero = porId(parqueaderoRepository, "Parqueadero", parqueaderoId);
        Rol rol = porId(rolRepository, "Rol", rolId);
        exigirPuedeAsignar(parqueadero, rol);
        if (motivo == null || motivo.trim().length() < MotivoValidator.DEFAULT_MIN_CHARS) {
            throw new BusinessException("motivo de desasignacion obligatorio (min 10 chars)", "ERR_MISSING_FIELDS");
        }
        UsuarioParqueadero asignacion = repository
                .findById(new UsuarioParqueadero.PK(usuarioId, parqueaderoId, rolId))
                .orElseThrow(() -> new ResourceNotFoundException("Asignacion", null));
        asignacion.setActivo(false);
        asignacion.setMotivoDesasignacion(motivo);
        asignacion.setDesasignadoEn(LocalDateTime.now());

        audit.log("usuario_parqueadero", null, "DESASIGNAR", datos(usuarioId, parqueadero, rol), null,
                parqueadero.getEmpresa().getId(), motivo);
    }

    /** Solo las de los parqueaderos que alcanza quien pregunta. */
    @Transactional(readOnly = true)
    public List<UsuarioParqueadero> asignacionesDeUsuario(Long usuarioId) {
        return repository.findByUsuarioId(usuarioId).stream()
                .filter(asignacion -> acceso.gestiona(asignacion.getParqueadero())).toList();
    }

    /** Quien administra un solo parqueadero nombra cajeros, pero no a otro como él. */
    private void exigirPuedeAsignar(Parqueadero parqueadero, Rol rol) {
        acceso.exigirEncargado();
        acceso.exigirGestion(parqueadero);
        if (acceso.alcance() == Alcance.PARQUEADEROS && !"OPERARIO_CAJA".equals(rol.getNombre())) {
            throw new AccessDeniedException("ADMIN_PARQUEADERO solo puede asignar OPERARIO_CAJA");
        }
    }

    private UsuarioParqueadero nueva(Usuario usuario, Parqueadero parqueadero, Rol rol) {
        UsuarioParqueadero asignacion = new UsuarioParqueadero();
        asignacion.setUsuario(usuario);
        asignacion.setParqueadero(parqueadero);
        asignacion.setRol(rol);
        asignacion.setAsignadoEn(LocalDateTime.now());
        asignacion.setAsignadoPorUsuarioId(acceso.miUsuarioId());
        return asignacion;
    }

    private static Map<String, Object> datos(Long usuarioId, Parqueadero parqueadero, Rol rol) {
        return Map.of("usuarioId", usuarioId, "parqueaderoId", parqueadero.getId(), "rol", rol.getNombre());
    }
}
