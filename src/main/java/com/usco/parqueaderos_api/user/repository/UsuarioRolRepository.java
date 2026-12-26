package com.usco.parqueaderos_api.user.repository;

import com.usco.parqueaderos_api.user.entity.UsuarioRol;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface UsuarioRolRepository extends JpaRepository<UsuarioRol, Long> {
    @EntityGraph(attributePaths = "rol")
    List<UsuarioRol> findByUsuarioId(Long usuarioId);

    @EntityGraph(attributePaths = "rol")
    List<UsuarioRol> findByUsuarioIdIn(Collection<Long> usuarioIds);

    boolean existsByUsuarioIdAndRolNombreIgnoreCase(Long usuarioId, String rolNombre);
}
