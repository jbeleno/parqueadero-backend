package com.usco.parqueaderos_api.parking.repository;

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

    /** Ni el punto (alias pp) ni lo que lo contiene están archivados. */
    String EN_EL_PLANO = "pp.estado.nombre <> 'ARCHIVADO' AND pp.subSeccion.estado.nombre <> 'ARCHIVADO' " +
            "AND pp.subSeccion.seccion.estado.nombre <> 'ARCHIVADO' " +
            "AND pp.subSeccion.seccion.nivel.estado.nombre <> 'ARCHIVADO'";

    @Override
    @EntityGraph(attributePaths = {"subSeccion", "tipoPuntoParqueo", "estado"})
    List<PuntoParqueo> findAll(Specification<PuntoParqueo> filtro, Sort orden);

    @EntityGraph(attributePaths = {"tipoPuntoParqueo", "estado"})
    List<PuntoParqueo> findBySubSeccionIdInAndEstadoNombreNot(List<Long> subSeccionIds, String estadoNombre);

    /** Con bloqueo: dos entradas a la vez no toman el mismo punto. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pp FROM PuntoParqueo pp WHERE pp.id = :id")
    Optional<PuntoParqueo> findByIdForUpdate(@Param("id") Long id);

    interface Cupo {
        Long getParqueaderoId();
        long getTotal();
        long getOcupados();
        long getReservados();
    }

    /** Un punto con un carro dentro cuenta como ocupado aunque además esté reservado o sea de una suscripción. */
    @Query(nativeQuery = true, value = """
            SELECT parqueadero_id AS "parqueaderoId", COUNT(*) AS "total",
                   COUNT(*) FILTER (WHERE ocupado) AS "ocupados",
                   COUNT(*) FILTER (WHERE reservado AND NOT ocupado) AS "reservados"
              FROM (SELECT s.parqueadero_id,
                           EXISTS (SELECT 1 FROM ticket t WHERE t.punto_parqueo_id = p.id AND t.estado = 'EN_CURSO') AS ocupado,
                           EXISTS (SELECT 1 FROM reserva r WHERE r.punto_parqueo_id = p.id
                                      AND r.estado IN ('PENDIENTE', 'CONFIRMADA')
                                      AND :ahora BETWEEN r.fecha_hora_inicio AND r.fecha_hora_fin)
                           OR EXISTS (SELECT 1 FROM suscripcion su WHERE su.punto_parqueo_reservado_id = p.id
                                         AND su.estado = 'ACTIVA' AND su.fecha_fin > :ahora) AS reservado
                      FROM punto_parqueo p
                      JOIN sub_seccion ss ON ss.id = p.sub_seccion_id
                      JOIN seccion s ON s.id = ss.seccion_id
                      JOIN nivel n ON n.id = s.nivel_id
                     WHERE s.parqueadero_id IN (:parqueaderoIds)
                       AND NOT EXISTS (SELECT 1 FROM estado e WHERE e.nombre = 'ARCHIVADO'
                                          AND e.id IN (p.estado_id, ss.estado_id, s.estado_id, n.estado_id))) puntos
             GROUP BY parqueadero_id
            """)
    List<Cupo> cupos(@Param("parqueaderoIds") Collection<Long> parqueaderoIds, @Param("ahora") LocalDateTime ahora);

    @EntityGraph(attributePaths = {"subSeccion", "tipoPuntoParqueo", "estado"})
    @Query("SELECT pp FROM PuntoParqueo pp WHERE pp.subSeccion.seccion.parqueadero.id = :parqueaderoId " +
           "AND " + EN_EL_PLANO + " ORDER BY pp.id")
    List<PuntoParqueo> findActiveByParqueaderoId(@Param("parqueaderoId") Long parqueaderoId);

    /**
     * Puntos de uso general que la cámara puede asignar a un vehículo: sin nadie dentro ni reservados para otro.
     * Los bloquea y se salta (-2) los que otra entrada está tomando en ese momento.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = SpecHints.HINT_SPEC_LOCK_TIMEOUT, value = "-2"))
    @Query("SELECT pp FROM PuntoParqueo pp " +
           "WHERE pp.subSeccion.seccion.parqueadero.id = :parqueaderoId AND " + EN_EL_PLANO + " " +
           "AND (LOWER(pp.tipoPuntoParqueo.nombre) LIKE '%plac%' OR LOWER(pp.tipoPuntoParqueo.nombre) LIKE '%publi%' " +
           "  OR LOWER(pp.tipoPuntoParqueo.nombre) LIKE '%general%' OR LOWER(pp.tipoPuntoParqueo.nombre) LIKE '%normal%') " +
           "AND NOT EXISTS (SELECT t.id FROM Ticket t WHERE t.puntoParqueo = pp AND t.estado = 'EN_CURSO') " +
           "AND NOT EXISTS (SELECT s.id FROM Suscripcion s WHERE s.puntoParqueoReservado = pp AND s.estado = 'ACTIVA' " +
           "  AND s.fechaFin > :ahora AND s.vehiculo.id <> :vehiculoId) " +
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
