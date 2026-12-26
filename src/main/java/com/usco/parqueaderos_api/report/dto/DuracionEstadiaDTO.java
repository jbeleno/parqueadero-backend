package com.usco.parqueaderos_api.report.dto;

import java.time.LocalDate;

/** Percentiles de los minutos que un vehículo estuvo dentro. */
public record DuracionEstadiaDTO(Long parqueaderoId, LocalDate desde, LocalDate hasta,
                                 double p50Minutos, double p75Minutos, double p95Minutos,
                                 double promedioMinutos, long ticketsAnalizados) {}
