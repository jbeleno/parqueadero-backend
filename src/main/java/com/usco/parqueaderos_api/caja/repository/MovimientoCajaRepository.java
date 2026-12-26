package com.usco.parqueaderos_api.caja.repository;

import com.usco.parqueaderos_api.caja.entity.MovimientoCaja;
import com.usco.parqueaderos_api.caja.entity.TipoMovimientoCaja;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MovimientoCajaRepository extends JpaRepository<MovimientoCaja, Long> {
    List<MovimientoCaja> findByCajaIdOrderByFechaHoraAsc(Long cajaId);

    Optional<MovimientoCaja> findFirstByPagoIdAndTipo(Long pagoId, TipoMovimientoCaja tipo);
}
