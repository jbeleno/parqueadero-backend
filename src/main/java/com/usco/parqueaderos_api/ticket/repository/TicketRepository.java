package com.usco.parqueaderos_api.ticket.repository;

import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    @Override
    @EntityGraph(attributePaths = {"parqueadero", "vehiculo", "puntoParqueo", "tarifa"})
    Page<Ticket> findAll(Specification<Ticket> filtro, Pageable pagina);

    @Override
    @EntityGraph(attributePaths = {"parqueadero", "vehiculo", "puntoParqueo", "tarifa"})
    Optional<Ticket> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Ticket t WHERE t.id = :id")
    Optional<Ticket> findByIdForUpdate(@Param("id") Long id);

    /** A lo sumo hay uno: lo garantiza un índice único. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Ticket t WHERE t.vehiculo.id = :vehiculoId AND t.parqueadero.id = :parqueaderoId " +
           "AND t.estado = 'EN_CURSO'")
    Optional<Ticket> findEnCursoForUpdate(@Param("vehiculoId") Long vehiculoId, @Param("parqueaderoId") Long parqueaderoId);

    Optional<Ticket> findFirstByVehiculoIdAndParqueaderoIdOrderByFechaHoraEntradaDesc(Long vehiculoId, Long parqueaderoId);

    boolean existsByPuntoParqueoIdAndEstado(Long puntoParqueoId, String estado);

    boolean existsByVehiculoIdAndParqueaderoIdAndEstado(Long vehiculoId, Long parqueaderoId, String estado);

    boolean existsByVehiculoIdAndEstado(Long vehiculoId, String estado);

    @EntityGraph(attributePaths = {"parqueadero", "vehiculo"})
    @Query("SELECT t FROM Ticket t WHERE t.estado = 'EN_CURSO' AND t.fechaHoraEntrada < :corte ORDER BY t.fechaHoraEntrada")
    List<Ticket> findEnCursoDesdeAntesDe(@Param("corte") LocalDateTime corte);

    boolean existsByVehiculoPersonaIdAndParqueaderoEmpresaIdNot(Long personaId, Long empresaId);

    /** Carros que siguen dentro de un punto que ya no está en el plano. */
    @Query("SELECT t.id FROM Ticket t JOIN t.puntoParqueo pp WHERE t.parqueadero.id = :parqueaderoId " +
           "AND t.estado = 'EN_CURSO' AND NOT (" + PuntoParqueoRepository.EN_EL_PLANO + ")")
    Set<Long> idsEnPuntosArchivados(@Param("parqueaderoId") Long parqueaderoId);

    long countByVehiculoId(Long vehiculoId);

    /** Tickets con algo por cobrar, descontado lo que pagó el saldo prepago, y sin factura vigente. */
    @EntityGraph(attributePaths = {"parqueadero", "vehiculo.persona", "tarifa"})
    @Query("SELECT t FROM Ticket t WHERE t.estado = 'CERRADO' " +
           "AND (:parqueaderoId IS NULL OR t.parqueadero.id = :parqueaderoId) " +
           "AND t.fechaHoraSalida BETWEEN :desde AND :hasta " +
           "AND t.montoCalculado + COALESCE((SELECT SUM(m.monto) FROM MovimientoSaldo m WHERE m.ticket = t), 0) > 0.01 " +
           "AND NOT EXISTS (SELECT f.id FROM Factura f WHERE f.ticket = t AND f.estado <> 'ANULADA') " +
           "ORDER BY t.fechaHoraSalida, t.id")
    List<Ticket> findCobrablesSinFactura(@Param("parqueaderoId") Long parqueaderoId,
                                         @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
