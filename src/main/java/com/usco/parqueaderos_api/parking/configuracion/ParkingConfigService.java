package com.usco.parqueaderos_api.parking.configuracion;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.parking.dto.config.FloorConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.ParkingLotConfigDTO;
import com.usco.parqueaderos_api.parking.entity.Nivel;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.NivelRepository;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.parking.service.ArchivadoSinCarros;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/**
 * El diseño completo de un parqueadero en una sola petición: se lee y se guarda entero.
 * Guardar deja el parqueadero igual que lo recibido: lo que falta se archiva.
 */
@Service
@RequiredArgsConstructor
public class ParkingConfigService {

    private final ParqueaderoRepository parqueaderoRepo;
    private final NivelRepository nivelRepo;
    private final EstadoRepository estadoRepo;
    private final ParqueaderoConfigGuardador parqueaderoGuardador;
    private final PisoConfigLector pisoLector;
    private final PisoConfigGuardador pisoGuardador;
    private final PisoConfigArchivador archivador;
    private final ArchivadoSinCarros archivadoSinCarros;
    private final ParkingConfigMapper mapper;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public ParkingLotConfigDTO getConfig(Long parqueaderoId) {
        Parqueadero parqueadero = porId(parqueaderoRepo, "Parqueadero", parqueaderoId);
        if (acceso.alcance() != Alcance.PROPIO) acceso.exigirGestion(parqueadero);
        return config(parqueadero, pisosVigentes(parqueaderoId).stream().map(pisoLector::leer).toList());
    }

    @Transactional
    public ParkingLotConfigDTO saveConfig(ParkingLotConfigDTO config) {
        acceso.exigirAdministrador();
        if (config.getParkingLot() == null) {
            throw new BusinessException("parkingLot es obligatorio", "ERR_MISSING_FIELDS");
        }
        Parqueadero parqueadero = parqueaderoGuardador.guardar(config.getParkingLot());

        return archivadoSinCarros.exigir(parqueadero.getId(), () -> config(parqueadero, guardarPisos(config, parqueadero)));
    }

    private List<FloorConfigDTO> guardarPisos(ParkingLotConfigDTO config, Parqueadero parqueadero) {
        Set<Long> pedidos = IdsConfig.deBase(config.getFloors(), FloorConfigDTO::getId);
        for (Nivel nivel : pisosVigentes(parqueadero.getId())) {
            if (!pedidos.contains(nivel.getId())) archivador.archivar(nivel);
        }
        List<FloorConfigDTO> guardados = new ArrayList<>();
        for (FloorConfigDTO piso : IdsConfig.lista(config.getFloors())) {
            guardados.add(pisoGuardador.guardar(piso, parqueadero));
        }
        return guardados;
    }

    @Transactional
    public void archivarParqueadero(Long parqueaderoId) {
        deleteConfig(parqueaderoId);
        porId(parqueaderoRepo, "Parqueadero", parqueaderoId).pasarA(estadoRepo.archivado());
    }

    @Transactional
    public void archivarNivel(Long nivelId) {
        Nivel nivel = porId(nivelRepo, "Nivel", nivelId);
        exigirAdministracion(nivel.getParqueadero());
        archivadoSinCarros.exigir(nivel.getParqueadero().getId(), () -> archivador.archivar(nivel));
    }

    /** Vacía el diseño; el parqueadero sigue activo y puede recibir otro. */
    @Transactional
    public void deleteConfig(Long parqueaderoId) {
        exigirAdministracion(porId(parqueaderoRepo, "Parqueadero", parqueaderoId));
        archivadoSinCarros.exigir(parqueaderoId, () -> nivelRepo.findByParqueaderoId(parqueaderoId).forEach(archivador::archivar));
    }

    private void exigirAdministracion(Parqueadero parqueadero) {
        acceso.exigirAdministrador();
        acceso.exigirGestion(parqueadero);
    }

    private List<Nivel> pisosVigentes(Long parqueaderoId) {
        return nivelRepo.findByParqueaderoIdAndEstadoNombreNot(parqueaderoId, "ARCHIVADO");
    }

    private ParkingLotConfigDTO config(Parqueadero parqueadero, List<FloorConfigDTO> pisos) {
        ParkingLotConfigDTO config = new ParkingLotConfigDTO();
        config.setParkingLot(mapper.toParkingLotInfo(parqueadero, pisos.size()));
        config.setFloors(pisos);
        return config;
    }
}
