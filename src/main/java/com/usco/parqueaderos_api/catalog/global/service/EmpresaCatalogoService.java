package com.usco.parqueaderos_api.catalog.global.service;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.global.entity.EmpresaCatalogoGlobalActivo;
import com.usco.parqueaderos_api.catalog.global.entity.ItemCatalogo;
import com.usco.parqueaderos_api.catalog.global.repository.EmpresaCatalogoGlobalActivoRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Qué opciones comunes acepta mi empresa. */
@Service
@RequiredArgsConstructor
public class EmpresaCatalogoService {

    private final EmpresaCatalogoGlobalActivoRepository elecciones;
    private final CatalogosGlobales catalogos;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<EmpresaCatalogoGlobalActivo> elecciones(String catalogo) {
        Long empresaId = miEmpresa();
        return elecciones.findByEmpresaIdAndCatalogo(empresaId, catalogos.deRutaONombre(catalogo).tabla());
    }

    @Transactional
    public EmpresaCatalogoGlobalActivo elegir(String catalogo, Long itemId, boolean aceptada) {
        acceso.exigirAdministrador();
        Long empresaId = miEmpresa();
        if (itemId == null) throw new BusinessException("itemId es obligatorio", "ERR_MISSING_FIELDS");
        String tabla = catalogos.deRutaONombre(catalogo).tabla();
        return guardar(elecciones.findByEmpresaIdAndCatalogoAndItemId(empresaId, tabla, itemId)
                .orElseGet(() -> nueva(empresaId, tabla, itemId)), aceptada);
    }

    /** @return cuántas opciones comunes hay */
    @Transactional
    public int elegirTodas(String catalogo, boolean aceptadas) {
        acceso.exigirAdministrador();
        Long empresaId = miEmpresa();
        Catalogo<?> elegido = catalogos.deRutaONombre(catalogo);
        Map<Long, EmpresaCatalogoGlobalActivo> yaElegidas = elecciones
                .findByEmpresaIdAndCatalogo(empresaId, elegido.tabla()).stream()
                .collect(Collectors.toMap(EmpresaCatalogoGlobalActivo::getItemId, Function.identity()));
        List<? extends ItemCatalogo> comunes = elegido.comunes();
        for (ItemCatalogo item : comunes) {
            guardar(Objects.requireNonNullElseGet(yaElegidas.get(item.getId()),
                    () -> nueva(empresaId, elegido.tabla(), item.getId())), aceptadas);
        }
        return comunes.size();
    }

    private EmpresaCatalogoGlobalActivo guardar(EmpresaCatalogoGlobalActivo eleccion, boolean aceptada) {
        eleccion.setActivo(aceptada);
        eleccion.setActualizadoPorUsuarioId(acceso.miUsuarioId());
        return elecciones.save(eleccion);
    }

    private static EmpresaCatalogoGlobalActivo nueva(Long empresaId, String tabla, Long itemId) {
        EmpresaCatalogoGlobalActivo eleccion = new EmpresaCatalogoGlobalActivo();
        eleccion.setEmpresaId(empresaId);
        eleccion.setCatalogo(tabla);
        eleccion.setItemId(itemId);
        return eleccion;
    }

    private Long miEmpresa() {
        Long empresaId = acceso.miEmpresaId();
        if (empresaId == null) throw new AccessDeniedException("Usuario sin empresa asociada");
        return empresaId;
    }
}
