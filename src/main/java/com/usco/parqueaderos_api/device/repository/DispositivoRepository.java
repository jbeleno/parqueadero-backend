package com.usco.parqueaderos_api.device.repository;

import com.usco.parqueaderos_api.device.entity.Dispositivo;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DispositivoRepository extends JpaRepository<Dispositivo, Long>, JpaSpecificationExecutor<Dispositivo> {

    @Override
    @EntityGraph(attributePaths = {"tipoDispositivo", "estado", "parqueadero", "subSeccion"})
    List<Dispositivo> findAll(Specification<Dispositivo> filtro, Sort orden);
}
