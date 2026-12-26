package com.usco.parqueaderos_api.caja.repository;

import com.usco.parqueaderos_api.caja.entity.MovimientoCaja;
import com.usco.parqueaderos_api.caja.entity.TipoMovimientoCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MovimientoCajaRepository extends JpaRepository<MovimientoCaja, Long> {
    List<MovimientoCaja> findByCajaIdOrderByFechaHoraAsc(Long cajaId);

    Optional<MovimientoCaja> findFirstByPagoIdAndTipoOrderByIdDesc(Long pagoId, TipoMovimientoCaja tipo);

    @Query("SELECT COALESCE(SUM(m.monto), 0) FROM MovimientoCaja m WHERE m.pago.id = :pagoId AND m.caja.id = :cajaId")
    double sumarDelPago(@Param("pagoId") Long pagoId, @Param("cajaId") Long cajaId);
}
