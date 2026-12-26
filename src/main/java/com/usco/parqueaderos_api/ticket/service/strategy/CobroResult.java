package com.usco.parqueaderos_api.ticket.service.strategy;

/**
 * @param montoCobrado  lo que cuesta el ticket; 0 si lo cubre una mensualidad o un pase
 * @param suscripcionId la suscripción que lo cubrió o de cuyo saldo salió; null con tarifa normal
 */
public record CobroResult(double montoCobrado, Long suscripcionId, String mensaje) {}
