package com.usco.parqueaderos_api.parking.configuracion;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.catalog.repository.TipoParqueaderoRepository;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.location.repository.CiudadRepository;
import com.usco.parqueaderos_api.parking.dto.config.ParkingLotInfoDTO;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.EmpresaRepository;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Los datos generales del parqueadero que vienen con su diseño. */
@Component
@RequiredArgsConstructor
class ParqueaderoConfigGuardador {

    private final ParqueaderoRepository parqueaderoRepo;
    private final EmpresaRepository empresaRepo;
    private final CiudadRepository ciudadRepo;
    private final TipoParqueaderoRepository tipoParqueaderoRepo;
    private final EstadoRepository estadoRepo;
    private final ControlAcceso acceso;

    Parqueadero guardar(ParkingLotInfoDTO info) {
        Parqueadero parqueadero = info.getId() == null ? nuevo(info) : existente(info.getId());
        parqueadero.setNombre(info.getName());
        parqueadero.setDireccion(info.getDireccion());
        parqueadero.setTelefono(info.getTelefono());
        parqueadero.setLatitud(info.getLatitud());
        parqueadero.setLongitud(info.getLongitud());
        parqueadero.setNumeroPuntosParqueo(info.getNumeroPuntosParqueo());
        parqueadero.setZonaHoraria(info.getZonaHoraria());
        parqueadero.setTiempoGraciaMinutos(info.getTiempoGraciaMinutos());
        parqueadero.setModoCobro(info.getModoCobro());
        if (info.getHoraInicio() != null) parqueadero.setHoraInicio(LocalTime.parse(info.getHoraInicio()));
        if (info.getHoraFin() != null) parqueadero.setHoraFin(LocalTime.parse(info.getHoraFin()));
        if (info.getEmpresaId() != null) {
            acceso.exigirEmpresa(info.getEmpresaId());
            parqueadero.setEmpresa(porId(empresaRepo, "Empresa", info.getEmpresaId()));
        }
        if (info.getCiudadId() != null) {
            parqueadero.setCiudad(porId(ciudadRepo, "Ciudad", info.getCiudadId()));
        }
        if (info.getTipoParqueaderoId() != null) {
            parqueadero.setTipoParqueadero(porId(tipoParqueaderoRepo, "TipoParqueadero", info.getTipoParqueaderoId()));
        }
        if (info.getEstadoId() != null) {
            parqueadero.setEstado(porId(estadoRepo, "Estado", info.getEstadoId()));
        }
        return parqueaderoRepo.save(parqueadero);
    }

    private Parqueadero existente(Long id) {
        Parqueadero parqueadero = porId(parqueaderoRepo, "Parqueadero", id);
        acceso.exigirGestion(parqueadero);
        return parqueadero;
    }

    /** Un ADMIN crea siempre en su empresa, venga la que venga en la petición. */
    private Parqueadero nuevo(ParkingLotInfoDTO info) {
        if (acceso.alcance() == Alcance.EMPRESA) info.setEmpresaId(acceso.miEmpresaId());
        Parqueadero parqueadero = new Parqueadero();
        parqueadero.setEstado(estadoRepo.findByNombreIgnoreCase("ACTIVO")
                .orElseThrow(() -> new ResourceNotFoundException("Estado ACTIVO no encontrado")));
        return parqueadero;
    }
}
