package com.usco.parqueaderos_api.parking.configuracion;

import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.catalog.entity.TipoPuntoParqueo;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.catalog.repository.TipoPuntoParqueoRepository;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.parking.dto.config.CameraAssignedSpotDTO;
import com.usco.parqueaderos_api.parking.dto.config.CameraConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.FloorConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.ParkingSpotConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.PathConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.SectionConfigDTO;
import com.usco.parqueaderos_api.parking.dto.config.SubsectionConfigDTO;
import com.usco.parqueaderos_api.parking.entity.Camara;
import com.usco.parqueaderos_api.parking.entity.Camino;
import com.usco.parqueaderos_api.parking.entity.Nivel;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.entity.Seccion;
import com.usco.parqueaderos_api.parking.entity.SubSeccion;
import com.usco.parqueaderos_api.parking.entity.TipoCamara;
import com.usco.parqueaderos_api.parking.repository.CamaraRepository;
import com.usco.parqueaderos_api.parking.repository.CaminoRepository;
import com.usco.parqueaderos_api.parking.repository.NivelRepository;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.parking.repository.SeccionRepository;
import com.usco.parqueaderos_api.parking.repository.SubSeccionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Guarda un piso: crea lo nuevo, actualiza lo que ya estaba y archiva lo que falta. */
@Component
@RequiredArgsConstructor
class PisoConfigGuardador {

    private final NivelRepository nivelRepo;
    private final SeccionRepository seccionRepo;
    private final SubSeccionRepository subSeccionRepo;
    private final PuntoParqueoRepository puntoRepo;
    private final CaminoRepository caminoRepo;
    private final CamaraRepository camaraRepo;
    private final TipoPuntoParqueoRepository tipoPuntoRepo;
    private final EstadoRepository estadoRepo;
    private final PisoConfigArchivador archivador;
    private final ParkingConfigCodec codec;
    private final ParkingConfigMapper mapper;

    FloorConfigDTO guardar(FloorConfigDTO dto, Parqueadero parqueadero) {
        Piso piso = new Piso(dto, nivel(dto, parqueadero), activo());
        archivador.archivarFaltantes(piso.nivel.getId(), dto);

        FloorConfigDTO guardado = new FloorConfigDTO();
        guardado.setId(piso.nivel.getId().toString());
        guardado.setName(piso.nivel.getNombre());
        guardado.setSections(secciones(piso));
        guardado.setSubsections(subSecciones(piso));
        guardado.setParkingSpots(puntos(piso));
        guardado.setPaths(caminos(piso));
        guardado.setCameras(camaras(piso));
        return guardado;
    }

    /** El piso que se está guardando y los padres ya creados, por el id con el que llegaron. */
    private static final class Piso {
        final FloorConfigDTO dto;
        final Nivel nivel;
        final Parqueadero parqueadero;
        final Estado activo;
        final Map<String, Seccion> secciones = new HashMap<>();
        final Map<String, SubSeccion> subSecciones = new HashMap<>();
        final Map<String, PuntoParqueo> puntos = new HashMap<>();

        Piso(FloorConfigDTO dto, Nivel nivel, Estado activo) {
            this.dto = dto;
            this.nivel = nivel;
            this.parqueadero = nivel.getParqueadero();
            this.activo = activo;
        }
    }

    private Nivel nivel(FloorConfigDTO dto, Parqueadero parqueadero) {
        Nivel nivel = IdsConfig.existente(dto.getId(), nivelRepo, Nivel::getParqueadero, parqueadero)
                .orElseGet(Nivel::new);
        nivel.setNombre(dto.getName());
        nivel.setParqueadero(parqueadero);
        nivel.pasarA(activo());
        return nivelRepo.save(nivel);
    }

    private List<SectionConfigDTO> secciones(Piso piso) {
        List<SectionConfigDTO> guardadas = new ArrayList<>();
        for (SectionConfigDTO dto : IdsConfig.lista(piso.dto.getSections())) {
            Seccion seccion = IdsConfig.existente(dto.getId(), seccionRepo, Seccion::getParqueadero, piso.parqueadero)
                    .orElseGet(Seccion::new);
            seccion.setNombre(dto.getName());
            seccion.setDescripcion(dto.getDescription());
            seccion.setAcronimo(dto.getAcronym());
            seccion.setCoordenadas(codec.serializeJson(dto.getCoordinates()));
            seccion.setParqueadero(piso.parqueadero);
            seccion.setNivel(piso.nivel);
            seccion.pasarA(piso.activo);
            piso.secciones.put(dto.getId(), seccionRepo.save(seccion));
            guardadas.add(mapper.toSectionConfig(seccion));
        }
        return guardadas;
    }

    private List<SubsectionConfigDTO> subSecciones(Piso piso) {
        List<SubsectionConfigDTO> guardadas = new ArrayList<>();
        for (SubsectionConfigDTO dto : IdsConfig.lista(piso.dto.getSubsections())) {
            Seccion padre = seccionPadre(dto.getParentSectionId(), piso)
                    .orElseThrow(() -> IdsConfig.sinPadre("parentSectionId", dto.getParentSectionId()));
            SubSeccion subSeccion = IdsConfig.existente(dto.getId(), subSeccionRepo, SubSeccion::parqueadero, piso.parqueadero)
                    .orElseGet(SubSeccion::new);
            subSeccion.setNombre(dto.getName());
            subSeccion.setDescripcion(dto.getDescription());
            subSeccion.setAcronimo(dto.getAcronym());
            subSeccion.setCoordenadas(codec.serializeJson(dto.getCoordinates()));
            subSeccion.setCantidadPuntos(dto.getParkingSpots());
            subSeccion.setSeccion(padre);
            subSeccion.pasarA(piso.activo);
            piso.subSecciones.put(dto.getId(), subSeccionRepo.save(subSeccion));
            guardadas.add(mapper.toSubsectionConfig(subSeccion));
        }
        return guardadas;
    }

    private List<ParkingSpotConfigDTO> puntos(Piso piso) {
        List<ParkingSpotConfigDTO> guardados = new ArrayList<>();
        TipoPuntoParqueo porDefecto = tipoPuntoRepo.findFirstByOrderByIdAsc().orElse(null);
        for (ParkingSpotConfigDTO dto : IdsConfig.lista(piso.dto.getParkingSpots())) {
            SubSeccion padre = IdsConfig.padre(dto.getSubsectionId(), piso.subSecciones, subSeccionRepo,
                            SubSeccion::parqueadero, piso.parqueadero)
                    .orElseThrow(() -> IdsConfig.sinPadre("subsectionId", dto.getSubsectionId()));
            PuntoParqueo punto = IdsConfig.existente(dto.getId(), puntoRepo, PuntoParqueo::parqueadero, piso.parqueadero)
                    .orElseGet(PuntoParqueo::new);
            punto.setNombre(dto.getAcronym() != null ? dto.getAcronym() : "Punto");
            punto.setAcronimo(dto.getAcronym());
            punto.setDescripcion(dto.getDescription());
            punto.setCoordenadas(codec.serializeJson(dto.getCoordinates()));
            punto.setSubSeccion(padre);
            punto.pasarA(piso.activo);
            if (dto.getType() != null) {
                tipoPuntoRepo.findByNombreIgnoreCase(dto.getType()).ifPresent(punto::setTipoPuntoParqueo);
            }
            if (punto.getTipoPuntoParqueo() == null) punto.setTipoPuntoParqueo(porDefecto);
            piso.puntos.put(dto.getId(), puntoRepo.save(punto));
            guardados.add(mapper.toParkingSpotConfig(punto));
        }
        return guardados;
    }

    private List<PathConfigDTO> caminos(Piso piso) {
        List<PathConfigDTO> guardados = new ArrayList<>();
        for (PathConfigDTO dto : IdsConfig.lista(piso.dto.getPaths())) {
            Camino camino = IdsConfig.existente(dto.getId(), caminoRepo, c -> c.getNivel().getParqueadero(), piso.parqueadero)
                    .orElseGet(Camino::new);
            camino.setTipo(dto.getType());
            camino.setCoordenadas(codec.serializeJson(dto.getCoordinates()));
            camino.setNivel(piso.nivel);
            camino.setEstado(piso.activo);
            guardados.add(mapper.toPathConfig(caminoRepo.save(camino)));
        }
        return guardados;
    }

    private List<CameraConfigDTO> camaras(Piso piso) {
        List<CameraConfigDTO> guardadas = new ArrayList<>();
        for (CameraConfigDTO dto : IdsConfig.lista(piso.dto.getCameras())) {
            Camara camara = IdsConfig.existente(dto.getId(), camaraRepo, Camara::parqueadero, piso.parqueadero)
                    .orElseGet(Camara::new);
            camara.setNombre(dto.getName());
            camara.setColor(dto.getColor());
            camara.setCoordenadas(codec.serializeCameraCoords(dto));
            camara.setAssignedSpots(codec.serializeJson(conIdGuardado(dto.getAssignedSpots(), piso)));
            camara.setNivel(piso.nivel);
            camara.pasarA(piso.activo);
            camara.setTipo(TipoCamara.fromString(dto.getTipo()));
            seccionPadre(dto.getParentSectionId(), piso).ifPresent(camara::setSeccion);
            guardadas.add(mapper.toCameraConfig(camaraRepo.save(camara)));
        }
        return guardadas;
    }

    /** Un punto creado en esta misma petición ya no se llama como llegó. */
    private static List<CameraAssignedSpotDTO> conIdGuardado(List<CameraAssignedSpotDTO> asignados, Piso piso) {
        if (asignados == null) return null;
        return asignados.stream().map(asignado -> {
            PuntoParqueo punto = piso.puntos.get(asignado.getSpotId());
            return punto == null ? asignado : new CameraAssignedSpotDTO(
                    punto.getId().toString(), asignado.getImageBox(), asignado.getImagePolygon());
        }).toList();
    }

    private Optional<Seccion> seccionPadre(String referencia, Piso piso) {
        return IdsConfig.padre(referencia, piso.secciones, seccionRepo, Seccion::getParqueadero, piso.parqueadero);
    }

    private Estado activo() {
        return estadoRepo.findByNombreIgnoreCase("ACTIVO")
                .orElseThrow(() -> new ResourceNotFoundException("Estado ACTIVO no encontrado"));
    }
}
