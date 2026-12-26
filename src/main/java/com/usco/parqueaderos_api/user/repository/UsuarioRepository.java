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
    @EntityGraph(attributePaths = "estado")
    Optional<Usuario> findByCorreo(String correo);

    /** Con bloqueo de fila: dos intentos a la vez no pueden contar como uno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE u.correo = :correo")
    Optional<Usuario> findByCorreoParaIntento(@Param("correo") String correo);

    boolean existsByCorreo(String correo);
    @Query("SELECT u.id FROM Usuario u WHERE u.persona.id = :personaId")
    List<Long> findIdsByPersonaId(@Param("personaId") Long personaId);

    boolean existsByPersonaIdAndEmpresaIdNot(Long personaId, Long empresaId);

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
