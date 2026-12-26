package com.usco.parqueaderos_api.parking.repository;

import com.usco.parqueaderos_api.parking.entity.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {
    List<Empresa> findByEstadoNombreNot(String estadoNombre);
    Optional<Empresa> findFirstByNombreIgnoreCaseOrderById(String nombre);

    /** Le da su configuración, sus métodos de pago y sus demás catálogos de partida. */
    @Modifying
    @Query(value = "CALL sembrar_empresa(:id)", nativeQuery = true)
    void sembrar(@Param("id") Long id);

    default Empresa crear(Empresa empresa) {
        Empresa creada = saveAndFlush(empresa);
        sembrar(creada.getId());
        return creada;
    }
}
