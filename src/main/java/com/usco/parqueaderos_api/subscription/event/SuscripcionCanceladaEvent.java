package com.usco.parqueaderos_api.subscription.event;

/** Se canceló una suscripción que tenía un punto reservado, y ese punto queda libre. */
public record SuscripcionCanceladaEvent(Long suscripcionId, Long puntoParqueoId, Long parqueaderoId) {}
