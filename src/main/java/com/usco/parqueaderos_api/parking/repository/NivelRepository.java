package com.usco.parqueaderos_api.parking.repository;

import com.usco.parqueaderos_api.parking.entity.Nivel;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NivelRepository extends JpaRepository<Nivel, Long>, JpaSpecificationExecutor<Nivel> {

    @Override
    @EntityGraph(attributePaths = {"parqueadero", "estado"})
    List<Nivel> findAll(Specification<Nivel> filtro, Sort orden);

    List<Nivel> findByParqueaderoId(Long parqueaderoId);
    List<Nivel> findByParqueaderoIdAndEstadoNombreNot(Long parqueaderoId, String estadoNombre);
}
