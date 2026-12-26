package com.usco.parqueaderos_api.user.repository;

import com.usco.parqueaderos_api.user.entity.Persona;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PersonaRepository extends JpaRepository<Persona, Long> {
    /** El documento no es único en la base: si hay varias, la primera. */
    Optional<Persona> findFirstByNumeroDocumentoOrderById(String numeroDocumento);

    boolean existsByNumeroDocumento(String numeroDocumento);
}
