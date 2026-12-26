package com.usco.parqueaderos_api.parking.repository;

import com.usco.parqueaderos_api.common.dto.Conteo;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.hibernate.jpa.SpecHints;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface PuntoParqueoRepository extends JpaRepository<PuntoParqueo, Long>, JpaSpecificationExecutor<PuntoParqueo> {

    @Override
    @EntityGraph(attributePaths = {"subSeccion", "tipoPuntoParqueo", "estado"})
    List<PuntoParqueo> findAll(Specification<PuntoParqueo> filtro, Sort orden);

    List<PuntoParqueo> findBySubSeccionId(Long subSeccionId);
    List<PuntoParqueo> findBySubSeccionIdIn(List<Long> subSeccionIds);
    @EntityGraph(attributePaths = {"tipoPuntoParqueo", "estado"})
    List<PuntoParqueo> findBySubSeccionIdInAndEstadoNombreNot(List<Long> subSeccionIds, String estadoNombre);

    /**
     * Bloqueo pesimista (FOR UPDATE) sobre el punto de parqueo.
     * Usar dentro de @Transactional al crear un ticket para serializar
     * intentos concurrentes de ocupar el mismo punto.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pp FROM PuntoParqueo pp WHERE pp.id = :id")
    Optional<PuntoParqueo> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT new com.usco.parqueaderos_api.common.dto.Conteo(pp.subSeccion.seccion.parqueadero.id, COUNT(pp)) " +
           "FROM PuntoParqueo pp WHERE pp.subSeccion.seccion.parqueadero.id IN :parqueaderoIds " +
           "AND pp.estado.nombre <> 'ARCHIVADO' GROUP BY pp.subSeccion.seccion.parqueadero.id")
    List<Conteo> contarPorParqueadero(@Param("parqueaderoIds") Collection<Long> parqueaderoIds);

    @EntityGraph(attributePaths = {"subSeccion", "tipoPuntoParqueo", "estado"})
    @Query("SELECT pp FROM PuntoParqueo pp WHERE pp.subSeccion.seccion.parqueadero.id = :parqueaderoId " +
           "AND pp.estado.nombre <> 'ARCHIVADO' ORDER BY pp.id")
    List<PuntoParqueo> findActiveByParqueaderoId(@Param("parqueaderoId") Long parqueaderoId);

    /**
     * Puntos de uso general que la cámara puede asignar a un vehículo: sin nadie dentro ni reservados para otro.
     * Los bloquea y se salta (-2) los que otra entrada está tomando en ese momento.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = SpecHints.HINT_SPEC_LOCK_TIMEOUT, value = "-2"))
    @Query("SELECT pp FROM PuntoParqueo pp " +
           "WHERE pp.subSeccion.seccion.parqueadero.id = :parqueaderoId AND pp.estado.nombre <> 'ARCHIVADO' " +
           "AND (LOWER(pp.tipoPuntoParqueo.nombre) LIKE '%plac%' OR LOWER(pp.tipoPuntoParqueo.nombre) LIKE '%publi%' " +
           "  OR LOWER(pp.tipoPuntoParqueo.nombre) LIKE '%general%' OR LOWER(pp.tipoPuntoParqueo.nombre) LIKE '%normal%') " +
           "AND NOT EXISTS (SELECT t.id FROM Ticket t WHERE t.puntoParqueo = pp AND t.estado = 'EN_CURSO') " +
           "AND NOT EXISTS (SELECT s.id FROM Suscripcion s WHERE s.puntoParqueoReservado = pp AND s.estado = 'ACTIVA' " +
           "  AND s.vehiculo.id <> :vehiculoId) " +
           "AND NOT EXISTS (SELECT r.id FROM Reserva r WHERE r.puntoParqueo = pp AND r.estado IN ('PENDIENTE', 'CONFIRMADA') " +
           "  AND :ahora BETWEEN r.fechaHoraInicio AND r.fechaHoraFin AND r.vehiculo.id <> :vehiculoId) " +
           "ORDER BY pp.id")
    List<PuntoParqueo> findLibresForUpdate(@Param("parqueaderoId") Long parqueaderoId, @Param("vehiculoId") Long vehiculoId,
                                           @Param("ahora") LocalDateTime ahora, Limit limite);

    /** IDs de puntos OCUPADOS (con ticket EN_CURSO) entre los dados. Para batch del estadoOperativo. */
    @Query("SELECT t.puntoParqueo.id FROM Ticket t " +
           "WHERE t.puntoParqueo.id IN :puntoIds AND t.estado = 'EN_CURSO'")
    Set<Long> idsOcupadosEntre(@Param("puntoIds") Collection<Long> puntoIds);

    /** Bulk soft-delete: archiva todos los puntos del nivel via subquery por subseccion->seccion. */
    @Modifying
    @Query("UPDATE PuntoParqueo pp SET pp.archivadoEn = LOCAL DATETIME, pp.estado.id = :archivadoId WHERE pp.subSeccion.id IN " +
           "(SELECT ss.id FROM SubSeccion ss WHERE ss.seccion.nivel.id = :nivelId)")
    int archivarPorNivelId(@Param("nivelId") Long nivelId, @Param("archivadoId") Long archivadoId);

    /** IDs de puntos RESERVADOS activos entre los dados. */
    @Query("SELECT r.puntoParqueo.id FROM Reserva r " +
           "WHERE r.puntoParqueo.id IN :puntoIds " +
           "AND r.estado IN ('PENDIENTE', 'CONFIRMADA') " +
           "AND :ahora BETWEEN r.fechaHoraInicio AND r.fechaHoraFin")
    Set<Long> idsReservadosEntre(@Param("puntoIds") Collection<Long> puntoIds,
                                            @Param("ahora") LocalDateTime ahora);
}
