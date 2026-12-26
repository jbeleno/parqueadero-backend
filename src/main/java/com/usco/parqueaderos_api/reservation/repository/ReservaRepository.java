package com.usco.parqueaderos_api.reservation.repository;

import com.usco.parqueaderos_api.common.dto.Conteo;
import com.usco.parqueaderos_api.reservation.entity.Reserva;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface ReservaRepository extends JpaRepository<Reserva, Long>, JpaSpecificationExecutor<Reserva> {

    @Override
    @EntityGraph(attributePaths = {"usuario", "vehiculo", "parqueadero", "puntoParqueo"})
    Page<Reserva> findAll(Specification<Reserva> filtro, Pageable pagina);

    @Query("SELECT COUNT(r) > 0 FROM Reserva r WHERE r.puntoParqueo.id = :puntoId AND r.estado IN :estados " +
           "AND r.fechaHoraInicio < :fin AND r.fechaHoraFin > :inicio AND r.id <> :propia")
    boolean haySolape(@Param("puntoId") Long puntoId, @Param("inicio") LocalDateTime inicio,
                      @Param("fin") LocalDateTime fin, @Param("estados") Collection<String> estados,
                      @Param("propia") Long propia);

    /** Reservas con punto asignado que están dentro de su horario. */
    @Query("SELECT new com.usco.parqueaderos_api.common.dto.Conteo(r.parqueadero.id, COUNT(r)) FROM Reserva r " +
           "WHERE r.parqueadero.id IN :parqueaderoIds AND r.estado IN ('PENDIENTE', 'CONFIRMADA') " +
           "AND r.puntoParqueo IS NOT NULL AND :ahora BETWEEN r.fechaHoraInicio AND r.fechaHoraFin " +
           "GROUP BY r.parqueadero.id")
    List<Conteo> contarVigentesPorParqueadero(@Param("parqueaderoIds") Collection<Long> parqueaderoIds,
                                              @Param("ahora") LocalDateTime ahora);

    long countByVehiculoId(Long vehiculoId);
}
