package com.usco.parqueaderos_api.parking.configuracion;

import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.parking.dto.config.CameraConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.FloorConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.ParkingSpotConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.PathConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.SectionConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.SubsectionConfigDTO;
import com.usco.parqueaderos_api.parking.entity.Camara;
import com.usco.parqueaderos_api.parking.entity.Camino;
import com.usco.parqueaderos_api.parking.entity.Nivel;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.entity.Seccion;
import com.usco.parqueaderos_api.parking.entity.SubSeccion;
import com.usco.parqueaderos_api.parking.repository.CamaraRepository;
import com.usco.parqueaderos_api.parking.repository.CaminoRepository;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.parking.repository.SeccionRepository;
import com.usco.parqueaderos_api.parking.repository.SubSeccionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Archiva lo que ya no está en el diseño. */
@Component
@RequiredArgsConstructor
class PisoConfigArchivador {

    private final SeccionRepository seccionRepo;
    private final SubSeccionRepository subSeccionRepo;
    private final PuntoParqueoRepository puntoRepo;
    private final CaminoRepository caminoRepo;
    private final CamaraRepository camaraRepo;
    private final EstadoRepository estadoRepo;
    private final PisoConfigLector lector;

    /** El piso con todo lo que cuelga de él. */
    void archivar(Nivel nivel) {
        Estado archivado = estadoRepo.archivado();
        nivel.setEstado(archivado);
        seccionRepo.archivarPorNivelId(nivel.getId(), archivado.getId());
        subSeccionRepo.archivarPorNivelId(nivel.getId(), archivado.getId());
        puntoRepo.archivarPorNivelId(nivel.getId(), archivado.getId());
        caminoRepo.archivarPorNivelId(nivel.getId(), archivado.getId());
        camaraRepo.archivarPorNivelId(nivel.getId(), archivado.getId());
    }

    /** Lo que el piso tiene guardado y no viene en {@code piso}. */
    void archivarFaltantes(Long nivelId, FloorConfigDTO piso) {
        Estado archivado = estadoRepo.archivado();
        PisoConfigLector.Contenido vigente = lector.vigente(nivelId);
        faltantes(vigente.puntos(), PuntoParqueo::getId, PuntoParqueo::setEstado, archivado,
                IdsConfig.deBase(piso.getParkingSpots(), ParkingSpotConfigDTO::getId));
        faltantes(vigente.subSecciones(), SubSeccion::getId, SubSeccion::setEstado, archivado,
                IdsConfig.deBase(piso.getSubsections(), SubsectionConfigDTO::getId));
        faltantes(vigente.secciones(), Seccion::getId, Seccion::setEstado, archivado,
                IdsConfig.deBase(piso.getSections(), SectionConfigDTO::getId));
        faltantes(vigente.caminos(), Camino::getId, Camino::setEstado, archivado,
                IdsConfig.deBase(piso.getPaths(), PathConfigDTO::getId));
        faltantes(vigente.camaras(), Camara::getId, Camara::setEstado, archivado,
                IdsConfig.deBase(piso.getCameras(), CameraConfigDTO::getId));
    }

    private static <T> void faltantes(List<T> vigentes, Function<T, Long> id, BiConsumer<T, Estado> ponerEstado,
                                      Estado archivado, Set<Long> pedidos) {
        vigentes.stream().filter(e -> !pedidos.contains(id.apply(e))).forEach(e -> ponerEstado.accept(e, archivado));
    }
}
