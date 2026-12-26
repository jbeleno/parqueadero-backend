package com.usco.parqueaderos_api.reservation.repository;

import com.usco.parqueaderos_api.common.dto.Conteo;
import com.usco.parqueaderos_api.reservation.entity.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    List<Reserva> findByUsuarioId(Long usuarioId);
    List<Reserva> findByParqueaderoId(Long parqueaderoId);
    List<Reserva> findByParqueaderoEmpresaId(Long empresaId);
    List<Reserva> findByEstado(String estado);

    /** Reservas con punto asignado que están dentro de su horario. */
    @Query("SELECT new com.usco.parqueaderos_api.common.dto.Conteo(r.parqueadero.id, COUNT(r)) FROM Reserva r " +
           "WHERE r.parqueadero.id IN :parqueaderoIds AND r.estado IN ('PENDIENTE', 'CONFIRMADA') " +
           "AND r.puntoParqueo IS NOT NULL AND :ahora BETWEEN r.fechaHoraInicio AND r.fechaHoraFin " +
           "GROUP BY r.parqueadero.id")
    List<Conteo> contarVigentesPorParqueadero(@Param("parqueaderoIds") Collection<Long> parqueaderoIds,
                                              @Param("ahora") LocalDateTime ahora);

    long countByVehiculoId(Long vehiculoId);
}
