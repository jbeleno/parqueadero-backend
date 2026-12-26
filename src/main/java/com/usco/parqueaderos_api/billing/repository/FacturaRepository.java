package com.usco.parqueaderos_api.billing.repository;

import com.usco.parqueaderos_api.billing.entity.Factura;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FacturaRepository extends JpaRepository<Factura, Long>, JpaSpecificationExecutor<Factura> {

    @Override
    @EntityGraph(attributePaths = {"parqueadero", "vehiculo", "resolucionDian"})
    List<Factura> findAll(Specification<Factura> filtro, Sort orden);

    @Override
    @EntityGraph(attributePaths = {"parqueadero", "vehiculo", "resolucionDian"})
    Page<Factura> findAll(Specification<Factura> filtro, Pageable pagina);

    @EntityGraph(attributePaths = {"parqueadero.empresa", "vehiculo"})
    List<Factura> findByVehiculoIdAndEstado(Long vehiculoId, String estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Factura f WHERE f.id = :id")
    Optional<Factura> findByIdForUpdate(@Param("id") Long id);

    /** A lo sumo hay una: lo garantiza un índice único. */
    @Query("SELECT f FROM Factura f WHERE f.ticket.id = :ticketId AND f.estado <> 'ANULADA'")
    Optional<Factura> findVigentePorTicket(@Param("ticketId") Long ticketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Factura f WHERE f.ticket.id = :ticketId AND f.estado = 'PENDIENTE'")
    Optional<Factura> findPendientePorTicketForUpdate(@Param("ticketId") Long ticketId);

    long countByVehiculoId(Long vehiculoId);
}
