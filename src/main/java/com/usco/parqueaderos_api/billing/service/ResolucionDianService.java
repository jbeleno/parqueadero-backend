package com.usco.parqueaderos_api.billing.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.billing.dto.ResolucionDianDTO;
import com.usco.parqueaderos_api.billing.entity.ResolucionDian;
import com.usco.parqueaderos_api.billing.repository.ResolucionDianRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.validation.MotivoValidator;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class ResolucionDianService {

    private final ResolucionDianRepository repo;
    private final ParqueaderoRepository parqueaderoRepository;
    private final ControlAcceso acceso;
    private final UsuarioNombreResolver nombres;

    @Transactional(readOnly = true)
    public List<ResolucionDianDTO> listarPorParqueadero(Long parqueaderoId) {
        Parqueadero p = porId(parqueaderoRepository, "Parqueadero", parqueaderoId);
        acceso.exigirGestion(p);
        return repo.findNoArchivadasPorParqueadero(parqueaderoId).stream()
                .map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public ResolucionDianDTO findPrincipal(Long parqueaderoId) {
        Parqueadero p = porId(parqueaderoRepository, "Parqueadero", parqueaderoId);
        acceso.exigirGestion(p);
        return repo.findPrincipalDeParqueadero(parqueaderoId)
                .map(this::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "ResolucionPrincipal", parqueaderoId));
    }

    @Transactional(readOnly = true)
    public ResolucionDianDTO findById(Long id) {
        ResolucionDian r = porId(repo, "ResolucionDian", id);
        acceso.exigirGestion(r.getParqueadero());
        return toDTO(r);
    }

    @Transactional
    @Auditable(tabla = "resolucion_dian", accion = "CREATE")
    public ResolucionDianDTO crear(ResolucionDianDTO dto) {
        Parqueadero p = porId(parqueaderoRepository, "Parqueadero", dto.getParqueaderoId());
        acceso.exigirGestion(p);
        validarRango(dto.getRangoInicial(), dto.getRangoFinal());
        validarVigencia(dto.getVigenteDesde(), dto.getVigenteHasta());

        ResolucionDian r = new ResolucionDian();
        copyFields(r, dto);
        r.setParqueadero(p);
        r.setConsecutivoActual(dto.getConsecutivoActual() != null
                ? dto.getConsecutivoActual()
                : Math.max(0, dto.getRangoInicial() - 1));
        r.setCreadoPorUsuarioId(acceso.miUsuarioId());
        r.setFechaCreacion(LocalDateTime.now());

        // Si es la PRIMERA del parqueadero, marcar como principal auto.
        boolean esPrimera = !repo.existsByParqueaderoIdAndArchivadaEnIsNull(p.getId());
        r.setPrincipal(esPrimera);

        try {
            return toDTO(repo.saveAndFlush(r));
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException(
                    "Ya existe otra resolucion principal activa en este parqueadero",
                    "ERR_RESOLUCION_PRINCIPAL_DUPLICADA");
        }
    }

    @Transactional
    @Auditable(tabla = "resolucion_dian", accion = "UPDATE")
    public ResolucionDianDTO actualizar(Long id, ResolucionDianDTO dto) {
        ResolucionDian r = porId(repo, "ResolucionDian", id);
        acceso.exigirGestion(r.getParqueadero());
        if (r.getArchivadaEn() != null) {
            throw new BusinessException(
                    "No se puede editar una resolucion archivada", "ERR_RESOLUCION_ARCHIVADA");
        }
        validarRango(dto.getRangoInicial(), dto.getRangoFinal());
        validarVigencia(dto.getVigenteDesde(), dto.getVigenteHasta());
        copyFields(r, dto);
        return toDTO(repo.save(r));
    }

    @Transactional
    @Auditable(tabla = "resolucion_dian", accion = "MARCAR_PRINCIPAL")
    public ResolucionDianDTO marcarPrincipal(Long id) {
        ResolucionDian r = porId(repo, "ResolucionDian", id);
        acceso.exigirGestion(r.getParqueadero());
        if (r.getArchivadaEn() != null) {
            throw new BusinessException(
                    "No se puede marcar como principal una resolucion archivada",
                    "ERR_RESOLUCION_ARCHIVADA");
        }
        if (Boolean.TRUE.equals(r.getPrincipal())) {
            return toDTO(r); // ya es principal
        }
        // Desactivar la anterior principal del mismo parqueadero
        repo.desactivarPrincipalDeParqueadero(r.getParqueadero().getId());
        r.setPrincipal(true);
        return toDTO(repo.save(r));
    }

    @Transactional
    @Auditable(tabla = "resolucion_dian", accion = "ARCHIVAR", requiereMotivo = true)
    public ResolucionDianDTO archivar(Long id, String motivo) {
        if (motivo == null || motivo.trim().length() < MotivoValidator.DEFAULT_MIN_CHARS) {
            throw new BusinessException(
                    "Motivo obligatorio (min 10 chars)", "ERR_MISSING_FIELDS");
        }
        ResolucionDian r = porId(repo, "ResolucionDian", id);
        acceso.exigirGestion(r.getParqueadero());
        if (r.getArchivadaEn() != null) return toDTO(r);
        // Si era la principal, des-marcar
        r.setPrincipal(false);
        r.setArchivadaEn(LocalDateTime.now());
        r.setMotivoArchivado(motivo);
        r.setArchivadoPorUsuarioId(acceso.miUsuarioId());
        return toDTO(repo.save(r));
    }

    // ── Helpers ──

    private void validarRango(Long ini, Long fin) {
        if (ini == null || fin == null || ini <= 0 || fin < ini) {
            throw new BusinessException(
                    "Rango invalido: rangoInicial debe ser > 0 y rangoFinal >= rangoInicial",
                    "ERR_RANGO_INVALIDO");
        }
    }

    private void validarVigencia(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            throw new BusinessException(
                    "Vigencia invalida: vigenteHasta debe ser >= vigenteDesde",
                    "ERR_VIGENCIA_INVALIDA");
        }
    }

    private void copyFields(ResolucionDian r, ResolucionDianDTO dto) {
        r.setNumeroResolucion(dto.getNumeroResolucion());
        r.setFechaResolucion(dto.getFechaResolucion());
        r.setTipoResolucion(dto.getTipoResolucion());
        r.setModalidad(dto.getModalidad());
        r.setPrefijo(dto.getPrefijo());
        r.setRangoInicial(dto.getRangoInicial());
        r.setRangoFinal(dto.getRangoFinal());
        r.setVigenteDesde(dto.getVigenteDesde());
        r.setVigenteHasta(dto.getVigenteHasta());
        r.setNombre(dto.getNombre());
        r.setDescripcion(dto.getDescripcion());
        r.setRegimenTributario(dto.getRegimenTributario());
    }

    public ResolucionDianDTO toDTO(ResolucionDian r) {
        ResolucionDianDTO dto = new ResolucionDianDTO();
        dto.setId(r.getId());
        if (r.getParqueadero() != null) {
            dto.setParqueaderoId(r.getParqueadero().getId());
            dto.setParqueaderoNombre(r.getParqueadero().getNombre());
        }
        dto.setNumeroResolucion(r.getNumeroResolucion());
        dto.setFechaResolucion(r.getFechaResolucion());
        dto.setTipoResolucion(r.getTipoResolucion());
        dto.setModalidad(r.getModalidad());
        dto.setPrefijo(r.getPrefijo());
        dto.setRangoInicial(r.getRangoInicial());
        dto.setRangoFinal(r.getRangoFinal());
        dto.setConsecutivoActual(r.getConsecutivoActual());
        dto.setVigenteDesde(r.getVigenteDesde());
        dto.setVigenteHasta(r.getVigenteHasta());
        dto.setNombre(r.getNombre());
        dto.setDescripcion(r.getDescripcion());
        dto.setRegimenTributario(r.getRegimenTributario());
        dto.setPrincipal(r.getPrincipal());
        dto.setEstadoCalculado(calcularEstado(r));
        dto.setCreadoPorUsuarioId(r.getCreadoPorUsuarioId());
        dto.setCreadoPorUsuarioNombre(nombres.nombreOf(r.getCreadoPorUsuarioId()));
        dto.setFechaCreacion(r.getFechaCreacion());
        dto.setArchivadaEn(r.getArchivadaEn());
        return dto;
    }

    private String calcularEstado(ResolucionDian r) {
        LocalDate hoy = LocalDate.now();
        long consecutivo = r.getConsecutivoActual() == null ? 0L : r.getConsecutivoActual();
        if (r.getArchivadaEn() != null)      return "ARCHIVADA";
        if (hoy.isBefore(r.getVigenteDesde())) return "NO_INICIADA";
        if (hoy.isAfter(r.getVigenteHasta()))  return "VENCIDA";
        if (consecutivo >= r.getRangoFinal())  return "AGOTADA";
        return "VIGENTE";
    }
}
