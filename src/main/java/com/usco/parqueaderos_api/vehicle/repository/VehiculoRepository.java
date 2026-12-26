package com.usco.parqueaderos_api.vehicle.repository;

import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {

    String NO_ARCHIVADO = " AND (:incluirArchivados = TRUE OR v.activo IS NULL OR v.activo = TRUE) ORDER BY v.id";

    /** Encuentra también las que se guardaron con guiones o en minúsculas; si hay dos, la que está escrita igual. */
    @Query(value = """
            SELECT * FROM vehiculo
             WHERE UPPER(REGEXP_REPLACE(placa, '[\\s.·-]', '', 'g')) = :placa
             ORDER BY placa <> :placa, id LIMIT 1""", nativeQuery = true)
    Optional<Vehiculo> findByPlacaNormalizada(@Param("placa") String placa);

    @EntityGraph(attributePaths = {"persona", "tipoVehiculo"})
    @Query("SELECT v FROM Vehiculo v WHERE 1 = 1" + NO_ARCHIVADO)
    List<Vehiculo> findTodos(@Param("incluirArchivados") boolean incluirArchivados);

    @EntityGraph(attributePaths = {"persona", "tipoVehiculo"})
    @Query("SELECT v FROM Vehiculo v WHERE v.persona.id = :personaId" + NO_ARCHIVADO)
    List<Vehiculo> findDePersona(@Param("personaId") Long personaId, @Param("incluirArchivados") boolean incluirArchivados);

    /** Los que han tenido un ticket o una reserva en algún parqueadero de la empresa. */
    @EntityGraph(attributePaths = {"persona", "tipoVehiculo"})
    @Query("SELECT v FROM Vehiculo v WHERE (" +
           "EXISTS (SELECT t.id FROM Ticket t WHERE t.vehiculo = v AND t.parqueadero.empresa.id = :empresaId) OR " +
           "EXISTS (SELECT r.id FROM Reserva r WHERE r.vehiculo = v AND r.parqueadero.empresa.id = :empresaId))" + NO_ARCHIVADO)
    List<Vehiculo> findByActividadEnEmpresa(@Param("empresaId") Long empresaId,
                                            @Param("incluirArchivados") boolean incluirArchivados);

    /** Los que han tenido un ticket en alguno de los parqueaderos. */
    @EntityGraph(attributePaths = {"persona", "tipoVehiculo"})
    @Query("SELECT v FROM Vehiculo v WHERE " +
           "EXISTS (SELECT t.id FROM Ticket t WHERE t.vehiculo = v AND t.parqueadero.id IN :parqueaderoIds)" + NO_ARCHIVADO)
    List<Vehiculo> findByActividadEnParqueaderos(@Param("parqueaderoIds") Collection<Long> parqueaderoIds,
                                                 @Param("incluirArchivados") boolean incluirArchivados);

    @Query("SELECT COUNT(t) > 0 FROM Ticket t WHERE t.vehiculo.id = :id AND t.parqueadero.id IN :parqueaderoIds")
    boolean tuvoActividadEn(@Param("id") Long id, @Param("parqueaderoIds") Collection<Long> parqueaderoIds);
}
