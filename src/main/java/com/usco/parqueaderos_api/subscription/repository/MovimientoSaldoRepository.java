package com.usco.parqueaderos_api.subscription.repository;

import com.usco.parqueaderos_api.subscription.entity.MovimientoSaldo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovimientoSaldoRepository extends JpaRepository<MovimientoSaldo, Long> {

    /** Historial de movimientos de una suscripcion, mas reciente primero. */
    List<MovimientoSaldo> findBySuscripcionIdOrderByFechaDesc(Long suscripcionId);

    /** Negativo si el ticket gastó saldo y nadie se lo ha devuelto. */
    @Query("SELECT COALESCE(SUM(m.monto), 0) FROM MovimientoSaldo m WHERE m.ticket.id = :ticketId")
    double sumarPorTicket(@Param("ticketId") Long ticketId);
}
