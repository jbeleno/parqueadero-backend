package com.usco.parqueaderos_api.vehicle.repository;

import com.usco.parqueaderos_api.vehicle.entity.Placa;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {

    String NO_ARCHIVADO = " AND (:incluirArchivados = TRUE OR v.activo IS NULL OR v.activo = TRUE)";

    String CON_LA_PLACA = " FROM vehiculo v WHERE UPPER(REGEXP_REPLACE(v.placa, '[\\s.·-]', '', 'g')) = :normal ";

    @Query(value = "SELECT v.*" + CON_LA_PLACA + """
             ORDER BY EXISTS (SELECT 1 FROM ticket t WHERE t.vehiculo_id = v.id AND t.estado = 'EN_CURSO') DESC,
                      UPPER(v.placa) <> UPPER(:escrita), v.placa <> :normal, v.id LIMIT 1""", nativeQuery = true)
    Optional<Vehiculo> findByPlacaNormalizada(@Param("normal") String normal, @Param("escrita") String escrita);

    /**
     * Encuentra también las que se guardaron con guiones o en minúsculas. Si hay dos, la que está dentro ahora: la cámara
     * y la caja tienen que hablar del mismo ticket. Si no hay ninguna dentro, la que está escrita igual.
     */
    default Optional<Vehiculo> findPorPlaca(String escrita) {
        return findByPlacaNormalizada(Placa.normalizar(escrita), escrita.trim());
    }

    @Query(value = "SELECT EXISTS (SELECT 1" + CON_LA_PLACA + "AND v.id <> :id)", nativeQuery = true)
    boolean otraTieneLaPlaca(@Param("normal") String normal, @Param("id") long id);

    @EntityGraph(attributePaths = {"persona", "tipoVehiculo"})
    @Query("SELECT v FROM Vehiculo v WHERE 1 = 1" + NO_ARCHIVADO)
    Page<Vehiculo> findTodos(@Param("incluirArchivados") boolean incluirArchivados, Pageable pagina);

    @EntityGraph(attributePaths = {"persona", "tipoVehiculo"})
    @Query("SELECT v FROM Vehiculo v WHERE v.persona.id = :personaId" + NO_ARCHIVADO)
    Page<Vehiculo> findDePersona(@Param("personaId") Long personaId,
                                 @Param("incluirArchivados") boolean incluirArchivados, Pageable pagina);

    /** Los que han tenido un ticket o una reserva en algún parqueadero de la empresa. */
    @EntityGraph(attributePaths = {"persona", "tipoVehiculo"})
    @Query("SELECT v FROM Vehiculo v WHERE (" +
           "EXISTS (SELECT t.id FROM Ticket t WHERE t.vehiculo = v AND t.parqueadero.empresa.id = :empresaId) OR " +
           "EXISTS (SELECT r.id FROM Reserva r WHERE r.vehiculo = v AND r.parqueadero.empresa.id = :empresaId))" + NO_ARCHIVADO)
    Page<Vehiculo> findByActividadEnEmpresa(@Param("empresaId") Long empresaId,
                                            @Param("incluirArchivados") boolean incluirArchivados, Pageable pagina);

    /** Los que han tenido un ticket en alguno de los parqueaderos. */
    @EntityGraph(attributePaths = {"persona", "tipoVehiculo"})
    @Query("SELECT v FROM Vehiculo v WHERE " +
           "EXISTS (SELECT t.id FROM Ticket t WHERE t.vehiculo = v AND t.parqueadero.id IN :parqueaderoIds)" + NO_ARCHIVADO)
    Page<Vehiculo> findByActividadEnParqueaderos(@Param("parqueaderoIds") Collection<Long> parqueaderoIds,
                                                 @Param("incluirArchivados") boolean incluirArchivados, Pageable pagina);

    @Query("SELECT COUNT(v) > 0 FROM Vehiculo v WHERE v.id = :id AND (" +
           "EXISTS (SELECT t.id FROM Ticket t WHERE t.vehiculo = v AND t.parqueadero.empresa.id = :empresaId) OR " +
           "EXISTS (SELECT r.id FROM Reserva r WHERE r.vehiculo = v AND r.parqueadero.empresa.id = :empresaId))")
    boolean tuvoActividadEnEmpresa(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Query("SELECT COUNT(t) > 0 FROM Ticket t WHERE t.vehiculo.id = :id AND t.parqueadero.id IN :parqueaderoIds")
    boolean tuvoActividadEn(@Param("id") Long id, @Param("parqueaderoIds") Collection<Long> parqueaderoIds);
}
