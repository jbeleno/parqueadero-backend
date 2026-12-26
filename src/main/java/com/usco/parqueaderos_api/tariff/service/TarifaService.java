package com.usco.parqueaderos_api.tariff.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.TipoVehiculoRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.validation.MotivoValidator;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.tariff.dto.TarifaDTO;
import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.tariff.repository.TarifaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class TarifaService {

    private final TarifaRepository tarifaRepository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final TipoVehiculoRepository tipoVehiculoRepository;
    private final ControlAcceso acceso;

    /** Un cliente ve las de todos los parqueaderos, para comparar antes de reservar. */
    @Transactional(readOnly = true)
    public List<TarifaDTO> findAll(boolean incluirArchivadas) {
        Specification<Tarifa> filtro = acceso.alcance() == Alcance.PROPIO
                ? Specification.unrestricted() : acceso.visibles("parqueadero");
        if (!incluirArchivadas) {
            filtro = filtro.and((tarifa, consulta, cb) ->
                    cb.or(cb.isNull(tarifa.get("activo")), cb.isTrue(tarifa.get("activo"))));
        }
        return tarifaRepository.findAll(filtro, Sort.by("id")).stream().map(TarifaService::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public TarifaDTO findById(Long id) {
        Tarifa tarifa = porId(tarifaRepository, "Tarifa", id);
        if (acceso.alcance() != Alcance.PROPIO) acceso.exigirGestion(tarifa.getParqueadero());
        return toDTO(tarifa);
    }

    @Transactional
    @Auditable(tabla = "tarifa", accion = "CREATE")
    public TarifaDTO save(TarifaDTO dto) {
        return guardar(new Tarifa(), dto);
    }

    @Transactional
    @Auditable(tabla = "tarifa", accion = "UPDATE")
    public TarifaDTO update(Long id, TarifaDTO dto) {
        return guardar(gestionable(id), dto);
    }

    @Transactional
    @Auditable(tabla = "tarifa", accion = "DELETE_FISICO")
    public void delete(Long id) {
        acceso.exigirSuperAdmin();
        tarifaRepository.delete(porId(tarifaRepository, "Tarifa", id));
    }

    @Transactional
    @Auditable(tabla = "tarifa", accion = "ARCHIVAR")
    public TarifaDTO archivar(Long id, String motivo) {
        if (motivo == null || motivo.trim().length() < MotivoValidator.DEFAULT_MIN_CHARS) {
            throw new BusinessException("motivo obligatorio (min 10 chars)", "ERR_MISSING_FIELDS");
        }
        Tarifa tarifa = gestionable(id);
        tarifa.setActivo(false);
        tarifa.setArchivadoEn(LocalDateTime.now());
        tarifa.setArchivadoPorUsuarioId(acceso.miUsuarioId());
        tarifa.setMotivoArchivado(motivo);
        return toDTO(tarifa);
    }

    @Transactional
    @Auditable(tabla = "tarifa", accion = "DESARCHIVAR")
    public TarifaDTO desarchivar(Long id) {
        Tarifa tarifa = gestionable(id);
        tarifa.setActivo(true);
        tarifa.setArchivadoEn(null);
        tarifa.setMotivoArchivado(null);
        return toDTO(tarifa);
    }

    private Tarifa gestionable(Long id) {
        Tarifa tarifa = porId(tarifaRepository, "Tarifa", id);
        acceso.exigirGestion(tarifa.getParqueadero());
        return tarifa;
    }

    private TarifaDTO guardar(Tarifa tarifa, TarifaDTO dto) {
        if (dto.getParqueaderoId() != null) {
            tarifa.setParqueadero(porId(parqueaderoRepository, "Parqueadero", dto.getParqueaderoId()));
        }
        acceso.exigirGestion(tarifa.getParqueadero());
        if (dto.getTipoVehiculoId() != null) {
            tarifa.setTipoVehiculo(porId(tipoVehiculoRepository, "TipoVehiculo", dto.getTipoVehiculoId()));
        }
        tarifa.setNombre(dto.getNombre());
        tarifa.setValor(dto.getValor());
        tarifa.setUnidad(dto.getUnidad());
        tarifa.setMinutosFraccion(dto.getMinutosFraccion());
        tarifa.setPrecioMensualidad(dto.getPrecioMensualidad());
        tarifa.setPrecioPaseDia(dto.getPrecioPaseDia());
        siViene(dto.getFechaInicioVigencia(), fecha -> tarifa.setFechaInicioVigencia(LocalDate.parse(fecha)));
        siViene(dto.getFechaFinVigencia(), fecha -> tarifa.setFechaFinVigencia(LocalDate.parse(fecha)));
        if (!tarifa.vigenciaValida()) {
            throw new BusinessException("La vigencia de la tarifa termina antes de empezar", "ERR_VIGENCIA_INVALIDA");
        }
        siViene(dto.getMinutosGracia(), tarifa::setMinutosGracia);
        siViene(dto.getValorMinimo(), tarifa::setValorMinimo);
        siViene(dto.getMinutosCubiertosPorMinimo(), tarifa::setMinutosCubiertosPorMinimo);
        siViene(dto.getValorMinimoReemplaza(), tarifa::setValorMinimoReemplaza);
        siViene(dto.getAplicaIva(), tarifa::setAplicaIva);
        siViene(dto.getIvaPorcentaje(), tarifa::setIvaPorcentaje);
        return toDTO(tarifaRepository.save(tarifa));
    }

    private static <V> void siViene(V valor, Consumer<V> poner) {
        if (valor != null) poner.accept(valor);
    }

    private static TarifaDTO toDTO(Tarifa tarifa) {
        TarifaDTO dto = new TarifaDTO();
        dto.setId(tarifa.getId());
        dto.setNombre(tarifa.getNombre());
        dto.setValor(tarifa.getValor());
        dto.setUnidad(tarifa.getUnidad());
        dto.setMinutosFraccion(tarifa.getMinutosFraccion());
        siViene(tarifa.getFechaInicioVigencia(), fecha -> dto.setFechaInicioVigencia(fecha.toString()));
        siViene(tarifa.getFechaFinVigencia(), fecha -> dto.setFechaFinVigencia(fecha.toString()));
        dto.setParqueaderoId(tarifa.getParqueadero().getId());
        dto.setParqueaderoNombre(tarifa.getParqueadero().getNombre());
        dto.setTipoVehiculoId(tarifa.getTipoVehiculo().getId());
        dto.setTipoVehiculoNombre(tarifa.getTipoVehiculo().getNombre());
        dto.setMinutosGracia(tarifa.getMinutosGracia());
        dto.setValorMinimo(tarifa.getValorMinimo());
        dto.setMinutosCubiertosPorMinimo(tarifa.getMinutosCubiertosPorMinimo());
        dto.setValorMinimoReemplaza(tarifa.getValorMinimoReemplaza());
        dto.setAplicaIva(tarifa.getAplicaIva());
        dto.setIvaPorcentaje(tarifa.getIvaPorcentaje());
        dto.setPrecioMensualidad(tarifa.getPrecioMensualidad());
        dto.setPrecioPaseDia(tarifa.getPrecioPaseDia());
        return dto;
    }
}
