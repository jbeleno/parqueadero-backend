package com.usco.parqueaderos_api.parking.repository;

import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ParqueaderoRepository extends JpaRepository<Parqueadero, Long>, JpaSpecificationExecutor<Parqueadero> {

    @Override
    @EntityGraph(attributePaths = {"ciudad", "empresa", "tipoParqueadero", "estado"})
    List<Parqueadero> findAll(Specification<Parqueadero> filtro, Sort orden);

    @Override
    @EntityGraph(attributePaths = {"ciudad", "empresa", "tipoParqueadero", "estado"})
    Optional<Parqueadero> findById(Long id);

    List<Parqueadero> findByEmpresaId(Long empresaId);

    @Query("SELECT p.id FROM Parqueadero p WHERE p.empresa.id = :empresaId")
    List<Long> findIdsByEmpresaId(@Param("empresaId") Long empresaId);

    @Query("SELECT p.empresa.id FROM Parqueadero p WHERE p.id = :id")
    Optional<Long> findEmpresaId(@Param("id") Long id);

    List<Parqueadero> findByIdIn(List<Long> ids);
    List<Parqueadero> findByCiudadId(Long ciudadId);

    interface Cercano {
        Long getId();
        double getMetros();
    }

    /** Activos y visibles para esa empresa. La expresión de la ubicación tiene que ser la de su índice. */
    @Query(value = """
            SELECT p.id AS id, ST_Distance(CAST(ST_SetSRID(ST_MakePoint(p.longitud, p.latitud), 4326) AS geography), aqui.punto) AS metros
              FROM parqueadero p
              JOIN empresa e ON e.id = p.empresa_id
              JOIN estado s ON s.id = p.estado_id AND upper(s.nombre) = 'ACTIVO'
             CROSS JOIN (SELECT CAST(ST_SetSRID(ST_MakePoint(:lng, :lat), 4326) AS geography) AS punto) aqui
             WHERE ST_DWithin(CAST(ST_SetSRID(ST_MakePoint(p.longitud, p.latitud), 4326) AS geography), aqui.punto, :radio)
               AND (:todas OR e.id = CAST(:empresaId AS bigint) OR lower(e.nombre) IN ('público', 'publico'))
             ORDER BY CAST(ST_SetSRID(ST_MakePoint(p.longitud, p.latitud), 4326) AS geography) <-> aqui.punto
             LIMIT :maximo""", nativeQuery = true)
    List<Cercano> findCercanos(@Param("lat") double lat, @Param("lng") double lng, @Param("radio") int radio,
                               @Param("todas") boolean todas, @Param("empresaId") Long empresaId, @Param("maximo") int maximo);

    @Query("SELECT p.id FROM Parqueadero p WHERE p.estado IS NULL OR LOWER(p.estado.nombre) <> 'archivado' ORDER BY p.id")
    List<Long> findIdsNoArchivados();

    /** Los no archivados de la empresa «Público» y los de la empresa indicada, si hay. */
    @EntityGraph(attributePaths = {"ciudad", "empresa", "tipoParqueadero", "estado"})
    @Query("SELECT p FROM Parqueadero p " +
           "WHERE (p.estado IS NULL OR LOWER(p.estado.nombre) <> 'archivado') " +
           "AND (" +
           "    LOWER(p.empresa.nombre) = 'público' " +
           " OR LOWER(p.empresa.nombre) = 'publico' " +
           " OR (:empresaIdUsuario IS NOT NULL AND p.empresa.id = :empresaIdUsuario)" +
           ") ORDER BY p.id")
    List<Parqueadero> findPublicosYDeMiEmpresa(@Param("empresaIdUsuario") Long empresaIdUsuario);
}
