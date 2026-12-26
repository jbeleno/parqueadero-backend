package com.usco.parqueaderos_api.parking.configuracion;

import com.usco.parqueaderos_api.parking.dto.config.FloorConfigDTO;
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

/** Lo que hay dibujado en un piso, sin lo archivado. */
@Component
@RequiredArgsConstructor
class PisoConfigLector {

    private static final String ARCHIVADO = "ARCHIVADO";

    private final SeccionRepository seccionRepo;
    private final SubSeccionRepository subSeccionRepo;
    private final PuntoParqueoRepository puntoRepo;
    private final CaminoRepository caminoRepo;
    private final CamaraRepository camaraRepo;
    private final ParkingConfigMapper mapper;

    record Contenido(List<Seccion> secciones, List<SubSeccion> subSecciones, List<PuntoParqueo> puntos,
                     List<Camino> caminos, List<Camara> camaras) {}

    Contenido vigente(Long nivelId) {
        List<Seccion> secciones = seccionRepo.findByNivelIdAndEstadoNombreNot(nivelId, ARCHIVADO);
        List<SubSeccion> subSecciones = secciones.isEmpty() ? List.of()
                : subSeccionRepo.findBySeccionIdInAndEstadoNombreNot(
                        secciones.stream().map(Seccion::getId).toList(), ARCHIVADO);
        List<PuntoParqueo> puntos = subSecciones.isEmpty() ? List.of()
                : puntoRepo.findBySubSeccionIdInAndEstadoNombreNot(
                        subSecciones.stream().map(SubSeccion::getId).toList(), ARCHIVADO);
        return new Contenido(secciones, subSecciones, puntos,
                caminoRepo.findByNivelIdAndEstadoNombreNot(nivelId, ARCHIVADO),
                camaraRepo.findByNivelIdAndEstadoNombreNot(nivelId, ARCHIVADO));
    }

    FloorConfigDTO leer(Nivel nivel) {
        Contenido contenido = vigente(nivel.getId());
        FloorConfigDTO piso = new FloorConfigDTO();
        piso.setId(nivel.getId().toString());
        piso.setName(nivel.getNombre());
        piso.setSections(contenido.secciones().stream().map(mapper::toSectionConfig).toList());
        piso.setSubsections(contenido.subSecciones().stream().map(mapper::toSubsectionConfig).toList());
        piso.setParkingSpots(contenido.puntos().stream().map(mapper::toParkingSpotConfig).toList());
        piso.setPaths(contenido.caminos().stream().map(mapper::toPathConfig).toList());
        piso.setCameras(contenido.camaras().stream().map(mapper::toCameraConfig).toList());
        return piso;
    }
}
