package com.usco.parqueaderos_api.tariff.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.tariff.dto.TarifaFranjaDTO;
import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.tariff.entity.TarifaFranja;
import com.usco.parqueaderos_api.tariff.repository.TarifaFranjaRepository;
import com.usco.parqueaderos_api.tariff.repository.TarifaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

@Service
@RequiredArgsConstructor
public class TarifaFranjaService {

    private final TarifaFranjaRepository franjaRepository;
    private final TarifaRepository tarifaRepository;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<TarifaFranjaDTO> findByTarifa(Long tarifaId) {
        Tarifa tarifa = porId(tarifaRepository, "Tarifa", tarifaId);
        acceso.exigirLectura(tarifa.getParqueadero());
        return franjaRepository.findByTarifaId(tarifaId).stream().map(TarifaFranjaService::toDTO).toList();
    }

    @Transactional
    @Auditable(tabla = "tarifa_franja", accion = "CREATE")
    public TarifaFranjaDTO save(TarifaFranjaDTO dto) {
        acceso.exigirAdministrador();
        if (dto.getTarifaId() == null) {
            throw new BusinessException("tarifaId es obligatorio", "ERR_MISSING_FIELDS");
        }
        Tarifa tarifa = porId(tarifaRepository, "Tarifa", dto.getTarifaId());
        acceso.exigirGestion(tarifa.getParqueadero());
        if (dto.getHoraInicio() == null || dto.getHoraFin() == null) {
            throw new BusinessException("horaInicio y horaFin son obligatorios", "ERR_MISSING_FIELDS");
        }
        if (dto.getValor() == null || dto.getValor() <= 0) {
            throw new BusinessException("valor debe ser mayor a cero", "ERR_INVALID_VALUE");
        }
        TarifaFranja franja = new TarifaFranja();
        franja.setTarifa(tarifa);
        franja.setNombre(dto.getNombre());
        franja.setHoraInicio(dto.getHoraInicio());
        franja.setHoraFin(dto.getHoraFin());
        franja.setValor(dto.getValor());
        franja.setSoloFinesDeSemana(Boolean.TRUE.equals(dto.getSoloFinesDeSemana()));
        franja.setActiva(dto.getActiva() == null || dto.getActiva());
        return toDTO(franjaRepository.save(franja));
    }

    @Transactional
    @Auditable(tabla = "tarifa_franja", accion = "DELETE_FISICO")
    public void delete(Long id) {
        acceso.exigirAdministrador();
        TarifaFranja franja = porId(franjaRepository, "TarifaFranja", id);
        acceso.exigirGestion(franja.getTarifa().getParqueadero());
        franjaRepository.delete(franja);
    }

    private static TarifaFranjaDTO toDTO(TarifaFranja franja) {
        return new TarifaFranjaDTO(franja.getId(), franja.getTarifa().getId(), franja.getNombre(), franja.getHoraInicio(),
                franja.getHoraFin(), franja.getValor(), franja.getSoloFinesDeSemana(), franja.getActiva());
    }
}
