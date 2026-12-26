package com.usco.parqueaderos_api.user.repository;

import com.usco.parqueaderos_api.user.entity.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    /** Sin distinguir mayúsculas; si dos cuentas viejas solo cambian en eso, la que está escrita igual. */
    String POR_CORREO = "SELECT u FROM Usuario u WHERE UPPER(u.correo) = UPPER(:correo) " +
            "ORDER BY CASE WHEN u.correo = :correo THEN 0 ELSE 1 END, u.id LIMIT 1";

    /** Con el correo tal como está guardado, que es el que lleva la sesión. */
    @EntityGraph(attributePaths = "estado")
    Optional<Usuario> findByCorreo(String correo);

    /** Con el correo que escribe una persona. */
    @Query(POR_CORREO)
    Optional<Usuario> findPorCorreo(@Param("correo") String correo);

    /** Con bloqueo de fila: dos intentos a la vez no pueden contar como uno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(POR_CORREO)
    Optional<Usuario> findByCorreoParaIntento(@Param("correo") String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    @Query("SELECT u.id FROM Usuario u WHERE u.persona.id = :personaId")
    List<Long> findIdsByPersonaId(@Param("personaId") Long personaId);

    @Query("SELECT COUNT(u) > 0 FROM Usuario u WHERE u.persona.id = :personaId " +
           "AND (u.empresa IS NULL OR u.empresa.id <> :empresaId)")
    boolean tieneCuentaFuera(@Param("personaId") Long personaId, @Param("empresaId") Long empresaId);

    @EntityGraph(attributePaths = {"persona", "estado", "empresa"})
    List<Usuario> findByEmpresaId(Long empresaId);

    @Override
    @EntityGraph(attributePaths = {"persona", "estado", "empresa"})
    List<Usuario> findAll(Sort orden);

    @Override
    @EntityGraph(attributePaths = {"persona", "estado"})
    Page<Usuario> findAll(Pageable pagina);

    @EntityGraph(attributePaths = {"persona", "estado"})
    Page<Usuario> findByEmpresaId(Long empresaId, Pageable pagina);
}
