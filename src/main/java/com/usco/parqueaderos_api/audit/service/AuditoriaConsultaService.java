package com.usco.parqueaderos_api.audit.service;

import com.usco.parqueaderos_api.audit.dto.AuditLogDTO;
import com.usco.parqueaderos_api.audit.entity.AuditLog;
import com.usco.parqueaderos_api.audit.repository.AuditLogRepository;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Predicate;

/** Lectura del registro de auditoría: SUPER_ADMIN todo, ADMIN lo de su empresa y el personal lo que hizo él. */
@Service
@RequiredArgsConstructor
public class AuditoriaConsultaService {

    private final AuditLogRepository repository;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public Page<AuditLogDTO> buscar(String tabla, Long usuarioId, Long empresaId, String accion,
                                    LocalDateTime desde, LocalDateTime hasta, Pageable pagina) {
        return (switch (acceso.alcance()) {
            case TODO -> repository.buscar(tabla, usuarioId, empresaId, accion, desde, hasta, pagina);
            case EMPRESA -> repository.buscar(tabla, usuarioId, miEmpresa(), accion, desde, hasta, pagina);
            case PARQUEADEROS, PROPIO ->
                    repository.buscar(tabla, acceso.miUsuarioId(), null, accion, desde, hasta, pagina);
        }).map(AuditoriaConsultaService::toDTO);
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> historiaDeRegistro(String tabla, Long registroId) {
        Predicate<AuditLog> alcanzable = switch (acceso.alcance()) {
            case TODO -> fila -> true;
            case EMPRESA -> {
                Long miEmpresa = miEmpresa();
                yield fila -> miEmpresa.equals(fila.getEmpresaId());
            }
            case PARQUEADEROS, PROPIO -> {
                Long yo = acceso.miUsuarioId();
                yield fila -> yo.equals(fila.getUsuarioId());
            }
        };
        return repository.findByTablaAndRegistroIdOrderByFechaHoraDesc(tabla, registroId).stream()
                .filter(alcanzable).map(AuditoriaConsultaService::toDTO).toList();
    }

    private Long miEmpresa() {
        Long miEmpresa = acceso.miEmpresaId();
        if (miEmpresa == null) throw new AccessDeniedException("Usuario sin empresa");
        return miEmpresa;
    }

    private static AuditLogDTO toDTO(AuditLog fila) {
        return new AuditLogDTO(
                fila.getId(), fila.getTabla(), fila.getRegistroId(), fila.getAccion(),
                fila.getUsuarioId(), fila.getEmpresaId(), fila.getOrigen(), fila.getMotivo(),
                fila.getValoresAntes(), fila.getValoresDespues(),
                fila.getRequestId(), fila.getEndpoint(), fila.getIp(), fila.getUserAgent(),
                fila.getFechaHora());
    }
}
