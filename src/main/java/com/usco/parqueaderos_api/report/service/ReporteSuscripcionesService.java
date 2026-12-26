package com.usco.parqueaderos_api.report.service;

import com.usco.parqueaderos_api.report.dto.ResumenSuscripcionesDTO;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.usco.parqueaderos_api.report.service.ConsultaTickets.decimal;
import static com.usco.parqueaderos_api.report.service.ConsultaTickets.entero;

@Service
@RequiredArgsConstructor
public class ReporteSuscripcionesService {

    private static final String RESUMEN = """
            SELECT COUNT(*) FILTER (WHERE estado = 'ACTIVA'),
                   COUNT(*) FILTER (WHERE estado = 'VENCIDA'),
                   COUNT(*) FILTER (WHERE estado = 'ACTIVA' AND fecha_fin BETWEEN :ahora AND :enSieteDias),
                   COUNT(*) FILTER (WHERE estado = 'ACTIVA' AND tipo = 'MENSUAL'),
                   COUNT(*) FILTER (WHERE estado = 'ACTIVA' AND tipo = 'PASE_DIA'),
                   COUNT(*) FILTER (WHERE estado = 'ACTIVA' AND tipo = 'ABONO_PREPAGO'),
                   SUM(saldo_restante) FILTER (WHERE estado = 'ACTIVA' AND tipo = 'ABONO_PREPAGO'),
                   COALESCE(SUM(monto_pagado) FILTER (WHERE fecha_creacion >= :haceUnMes), 0)
                   + (SELECT COALESCE(SUM(m.monto), 0) FROM movimiento_saldo m JOIN suscripcion s ON s.id = m.suscripcion_id
                       WHERE s.parqueadero_id = :parqueadero AND m.tipo = 'ABONO' AND m.fecha >= :haceUnMes)
              FROM suscripcion
             WHERE parqueadero_id = :parqueadero
            """;

    private final AccesoReportes acceso;
    private final EntityManager em;

    @Transactional(readOnly = true)
    public ResumenSuscripcionesDTO resumen(Long parqueaderoId) {
        acceso.exigir(parqueaderoId);
        LocalDateTime ahora = LocalDateTime.now();
        Object[] f = (Object[]) em.createNativeQuery(RESUMEN)
                .setParameter("parqueadero", parqueaderoId)
                .setParameter("ahora", ahora)
                .setParameter("enSieteDias", ahora.plusDays(7))
                .setParameter("haceUnMes", ahora.minusDays(30))
                .getSingleResult();
        return ResumenSuscripcionesDTO.builder().parqueaderoId(parqueaderoId)
                .activas(entero(f[0])).vencidas(entero(f[1])).vencenEnSieteDias(entero(f[2]))
                .mensuales(entero(f[3])).pasesDia(entero(f[4])).abonosPrepago(entero(f[5]))
                .saldoTotalEnAbonos(decimal(f[6])).ingresosUltimoMes(decimal(f[7]))
                .build();
    }
}
