package com.usco.parqueaderos_api.catalog.global.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.global.entity.ItemCatalogo;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.numero;
import static com.usco.parqueaderos_api.catalog.global.service.CamposCatalogo.texto;

/** Edición de los catálogos: lo común es de SUPER_ADMIN y lo propio de una empresa, de su ADMIN. */
@Service
@RequiredArgsConstructor
public class CatalogoAdminService {

    private final CatalogosGlobales catalogos;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public List<? extends ItemCatalogo> listar(String ruta) {
        Catalogo<?> catalogo = catalogos.deRuta(ruta);
        return acceso.alcance() == Alcance.TODO ? catalogo.repositorio().findAll() : catalogo.todos(acceso.miEmpresaId());
    }

    @Transactional(readOnly = true)
    public ItemCatalogo obtener(String ruta, Long id) {
        ItemCatalogo item = catalogos.deRuta(ruta).porId(id);
        if (item.getEmpresaId() != null) acceso.exigirEmpresa(item.getEmpresaId());
        return item;
    }

    /** Lo que crea un ADMIN es de su empresa salvo que diga otra cosa. */
    @Transactional
    public ItemCatalogo crear(String ruta, Map<String, Object> campos) {
        Catalogo<?> catalogo = catalogos.deRuta(ruta);
        Long pedida = numero(campos.get("empresaId"));
        Long empresaId = pedida == null && acceso.alcance() != Alcance.TODO ? acceso.miEmpresaId() : pedida;
        exigirEdicion(empresaId);
        if (vacio(campos.get("codigo")) || vacio(campos.get("nombre"))) {
            throw new BusinessException("codigo y nombre son obligatorios", "ERR_MISSING_FIELDS");
        }
        return catalogo.crear(empresaId, campos);
    }

    @Transactional
    public ItemCatalogo actualizar(String ruta, Long id, Map<String, Object> campos) {
        return editar(catalogos.deRuta(ruta), id, campos);
    }

    @Transactional
    public ItemCatalogo activar(String ruta, Long id, boolean activo) {
        return editar(catalogos.deRuta(ruta), id, Map.of("activo", activo));
    }

    private <T extends ItemCatalogo> T editar(Catalogo<T> catalogo, Long id, Map<String, Object> campos) {
        T item = catalogo.porId(id);
        exigirEdicion(item.getEmpresaId());
        return catalogo.actualizar(item, campos);
    }

    private void exigirEdicion(Long empresaId) {
        acceso.exigirAdministrador();
        if (empresaId == null) acceso.exigirSuperAdmin();
        else acceso.exigirEmpresa(empresaId);
    }

    private static boolean vacio(Object valor) {
        return valor == null || texto(valor).isBlank();
    }
}
