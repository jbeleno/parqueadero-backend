package com.usco.parqueaderos_api.subscription.entity;

/** Por qué cambió el saldo: distingue lo que puso el cliente de lo que corrigió el operador. */
public enum TipoMovimiento {
    /** Cliente carga saldo (monto > 0). */
    ABONO,
    /** Salida del vehiculo descuenta saldo (monto < 0). */
    CONSUMO,
    /** Reverso por anulacion de ticket que descontó (devuelve saldo). */
    REVERSO,
    /** Ajuste manual del operador con justificacion (perdida, regalo, correccion). */
    AJUSTE
}
