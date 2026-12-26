package com.usco.parqueaderos_api.placa.repository;

import com.usco.parqueaderos_api.placa.entity.PlacaEspecial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PlacaEspecialRepository extends JpaRepository<PlacaEspecial, Long> {

    List<PlacaEspecial> findByParqueaderoIdAndRetiradaEnIsNullOrderByPlaca(Long parqueaderoId);

    Optional<PlacaEspecial> findByIdAndParqueaderoIdAndRetiradaEnIsNull(Long id, Long parqueaderoId);

    Optional<PlacaEspecial> findByParqueaderoIdAndPlacaAndRetiradaEnIsNull(Long parqueaderoId, String placa);

    @Query("SELECT p FROM PlacaEspecial p WHERE p.parqueadero.id = :parqueaderoId AND p.placa = :placa AND p.tipo = :tipo "
            + "AND p.retiradaEn IS NULL AND (p.vigenteHasta IS NULL OR p.vigenteHasta >= :hoy)")
    Optional<PlacaEspecial> findVigente(@Param("parqueaderoId") Long parqueaderoId, @Param("placa") String placa,
                                        @Param("tipo") PlacaEspecial.Tipo tipo, @Param("hoy") LocalDate hoy);
}
