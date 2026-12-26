package com.usco.parqueaderos_api.report.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.util.Buscar;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Las cifras de un parqueadero las ve quien administra su empresa. */
@Component
@RequiredArgsConstructor
class AccesoReportes {

    private final ControlAcceso acceso;
    private final ParqueaderoRepository parqueaderos;

    Parqueadero exigir(Long parqueaderoId) {
        acceso.exigirAdministrador();
        Parqueadero parqueadero = Buscar.porId(parqueaderos, "Parqueadero", parqueaderoId);
        acceso.exigirGestion(parqueadero);
        return parqueadero;
    }
}
