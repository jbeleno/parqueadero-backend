package com.usco.parqueaderos_api.caja.repository;

import com.usco.parqueaderos_api.caja.entity.Caja;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CajaRepository extends JpaRepository<Caja, Long> {

    Optional<Caja> findFirstByUsuarioIdAndEstado(Long usuarioId, String estado);

    @EntityGraph(attributePaths = {"parqueadero", "usuario"})
    List<Caja> findByParqueaderoIdOrderByAbiertaEnDesc(Long parqueaderoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Caja c WHERE c.id = :id")
    Optional<Caja> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Caja c WHERE c.usuario.id = :usuarioId AND c.estado = 'ABIERTA'")
    Optional<Caja> findAbiertaDeUsuarioForUpdate(@Param("usuarioId") Long usuarioId);
}
