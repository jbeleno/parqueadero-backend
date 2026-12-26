package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.parking.dto.BusquedaCercana;
import com.usco.parqueaderos_api.parking.dto.ParqueaderoCercanoDTO;
import com.usco.parqueaderos_api.parking.dto.ParqueaderoDTO;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository.Cercano;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Qué parqueaderos hay cerca de un punto, del más próximo al más lejano, con su cupo de ahora. */
@Service
@RequiredArgsConstructor
public class CercaniaService {

    private static final int MAXIMO = 50;

    private final ParqueaderoRepository parqueaderoRepository;
    private final ParqueaderoService parqueaderos;
    private final ControlAcceso acceso;

    /** Los mismos que {@code /publicos}: los abiertos a cualquiera y los de la empresa de quien busca. */
    @Transactional(readOnly = true)
    public List<ParqueaderoCercanoDTO> buscar(BusquedaCercana busqueda) {
        List<Cercano> cercanos = parqueaderoRepository.findCercanos(busqueda.lat(), busqueda.lng(), busqueda.radio(),
                acceso.alcance() == Alcance.TODO, acceso.miEmpresaId(), MAXIMO);
        Map<Long, ParqueaderoDTO> porId = parqueaderos.findByIds(cercanos.stream().map(Cercano::getId).toList()).stream()
                .collect(Collectors.toMap(ParqueaderoDTO::getId, Function.identity()));
        return cercanos.stream().sorted(Comparator.comparingDouble(Cercano::getMetros))
                .map(cercano -> new ParqueaderoCercanoDTO(Math.round(cercano.getMetros()), porId.get(cercano.getId())))
                .filter(cercano -> !busqueda.conCupo() || cercano.parqueadero().getPuntosDisponibles() > 0)
                .toList();
    }
}
