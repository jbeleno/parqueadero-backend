package com.usco.parqueaderos_api.catalog.service;

import com.usco.parqueaderos_api.catalog.entity.CatalogoConEstado;
import com.usco.parqueaderos_api.catalog.entity.CatalogoSistema;
import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.catalog.repository.EstadoRepository;
import com.usco.parqueaderos_api.common.util.Buscar;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Function;

/** El mantenimiento de los catálogos del sistema, igual para todos. */
@Service
@RequiredArgsConstructor
public class CatalogoSistemaService {

    private final EstadoRepository estados;

    @Transactional(readOnly = true)
    public <T extends CatalogoSistema, R> List<R> listar(JpaRepository<T, Long> repositorio, Function<T, R> respuesta) {
        return repositorio.findAll().stream().map(respuesta).toList();
    }

    @Transactional(readOnly = true)
    public <T extends CatalogoSistema, R> R obtener(JpaRepository<T, Long> repositorio, String nombre, Long id,
                                                    Function<T, R> respuesta) {
        return respuesta.apply(Buscar.porId(repositorio, nombre, id));
    }

    @Transactional
    public <T extends CatalogoSistema, R> R crear(JpaRepository<T, Long> repositorio, T item, Function<T, R> respuesta) {
        item.setId(null);
        if (item instanceof CatalogoConEstado conEstado) conEstado.setEstado(estadoDe(conEstado));
        return respuesta.apply(repositorio.save(item));
    }

    @Transactional
    public <T extends CatalogoSistema, R> R actualizar(JpaRepository<T, Long> repositorio, String nombre, Long id,
                                                       T cambios, Function<T, R> respuesta) {
        T item = Buscar.porId(repositorio, nombre, id);
        item.setNombre(cambios.getNombre());
        item.setDescripcion(cambios.getDescripcion());
        if (item instanceof CatalogoConEstado conEstado && cambios instanceof CatalogoConEstado pedido) {
            Estado estado = estadoDe(pedido);
            if (estado != null) conEstado.setEstado(estado);
        }
        return respuesta.apply(repositorio.saveAndFlush(item));
    }

    @Transactional
    public <T extends CatalogoSistema> void eliminar(JpaRepository<T, Long> repositorio, String nombre, Long id) {
        repositorio.delete(Buscar.porId(repositorio, nombre, id));
    }

    private Estado estadoDe(CatalogoConEstado item) {
        Estado pedido = item.getEstado();
        return pedido == null || pedido.getId() == null ? null : Buscar.porId(estados, "Estado", pedido.getId());
    }
}
