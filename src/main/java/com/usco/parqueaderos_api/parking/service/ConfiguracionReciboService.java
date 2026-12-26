package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.audit.service.AuditService;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.parking.dto.ConfiguracionReciboDTO;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Lo que cada parqueadero escribe en sus recibos. Al cambiarlo, lo que no viene se queda como estaba. */
@Service
@RequiredArgsConstructor
public class ConfiguracionReciboService {

    private final ParqueaderoRepository parqueaderoRepository;
    private final ControlAcceso acceso;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public ConfiguracionReciboDTO obtener(Long parqueaderoId) {
        Parqueadero p = porId(parqueaderoRepository, "Parqueadero", parqueaderoId);
        acceso.exigirAsignadoSiEsPersonal(parqueaderoId);
        return toDTO(p);
    }

    @Transactional
    public ConfiguracionReciboDTO actualizar(Long parqueaderoId, ConfiguracionReciboDTO dto) {
        Parqueadero p = porId(parqueaderoRepository, "Parqueadero", parqueaderoId);
        acceso.exigirEncargado();
        acceso.exigirGestion(p);

        ConfiguracionReciboDTO antes = toDTO(p);

        if (dto.getResolucionDian() != null) p.setResolucionDian(dto.getResolucionDian());
        if (dto.getPieRecibo() != null) p.setPieRecibo(dto.getPieRecibo());
        if (dto.getEncabezadoRecibo() != null) p.setEncabezadoRecibo(dto.getEncabezadoRecibo());
        if (dto.getRegimenTributario() != null) p.setRegimenTributario(dto.getRegimenTributario());
        if (dto.getLogoUrl() != null) p.setLogoUrl(dto.getLogoUrl());
        if (dto.getPolizaNumero() != null) p.setPolizaNumero(dto.getPolizaNumero());
        if (dto.getPolizaAseguradora() != null) p.setPolizaAseguradora(dto.getPolizaAseguradora());
        if (dto.getReclamaciones() != null) p.setReclamaciones(dto.getReclamaciones());

        ConfiguracionReciboDTO despues = toDTO(parqueaderoRepository.save(p));
        audit.log("parqueadero", parqueaderoId, "UPDATE_RECIBO_CONFIG", antes, despues, p.getEmpresa().getId());
        return despues;
    }

    private static ConfiguracionReciboDTO toDTO(Parqueadero p) {
        return new ConfiguracionReciboDTO(p.getResolucionDian(), p.getPieRecibo(), p.getEncabezadoRecibo(),
                p.getRegimenTributario(), p.getLogoUrl(), p.getPolizaNumero(), p.getPolizaAseguradora(), p.getReclamaciones());
    }
}
