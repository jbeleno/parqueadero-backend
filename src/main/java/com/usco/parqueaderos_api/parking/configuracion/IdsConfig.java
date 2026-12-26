package com.usco.parqueaderos_api.parking.configuracion;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Los ids del diseño: numéricos si ya están en la base, y un texto cualquiera si el editor los acaba de crear. */
final class IdsConfig {

    private IdsConfig() {}

    static <T> List<T> lista(List<T> elementos) {
        return elementos == null ? List.of() : elementos;
    }

    static <T> Set<Long> deBase(List<T> elementos, Function<T, String> id) {
        return lista(elementos).stream().map(id).map(IdsConfig::numero).filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    /** El elemento ya guardado, o vacío si es nuevo. Corta si es de otro parqueadero. */
    static <T> Optional<T> existente(String id, CrudRepository<T, Long> repositorio,
                                     Function<T, Parqueadero> duenoDe, Parqueadero parqueadero) {
        Long numero = numero(id);
        if (numero == null) return Optional.empty();
        Optional<T> encontrado = repositorio.findById(numero);
        encontrado.ifPresent(e -> {
            if (!parqueadero.getId().equals(duenoDe.apply(e).getId())) {
                throw new BusinessException("El elemento " + id + " es de otro parqueadero", "ERR_ESTRUCTURA_AJENA");
            }
        });
        return encontrado;
    }

    /** El padre al que apunta {@code referencia}: uno de esta misma petición o uno ya guardado. */
    static <T> Optional<T> padre(String referencia, Map<String, T> deEstaPeticion, CrudRepository<T, Long> repositorio,
                                 Function<T, Parqueadero> duenoDe, Parqueadero parqueadero) {
        if (referencia == null) return Optional.empty();
        T nuevo = deEstaPeticion.get(referencia);
        return nuevo != null ? Optional.of(nuevo) : existente(referencia, repositorio, duenoDe, parqueadero);
    }

    static BusinessException sinPadre(String campo, String referencia) {
        return new BusinessException(campo + " no apunta a ningún elemento: " + referencia, "ERR_INVALID_STATE");
    }

    private static Long numero(String id) {
        if (id == null) return null;
        try {
            return Long.valueOf(id);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
