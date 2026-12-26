package com.usco.parqueaderos_api.tariff.repository;

import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TarifaRepository extends JpaRepository<Tarifa, Long>, JpaSpecificationExecutor<Tarifa> {

    @Override
    @EntityGraph(attributePaths = {"parqueadero", "tipoVehiculo"})
    List<Tarifa> findAll(Specification<Tarifa> filtro, Sort orden);

    @Query("SELECT t FROM Tarifa t WHERE t.parqueadero.id = :parqueaderoId AND (t.activo IS NULL OR t.activo = TRUE) " +
           "ORDER BY t.id")
    List<Tarifa> findActivas(@Param("parqueaderoId") Long parqueaderoId);
}
