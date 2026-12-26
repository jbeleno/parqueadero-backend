package com.usco.parqueaderos_api.report.dto;

/** Entradas de una hora del día; {@code ocupacionPct} va de 0 a 1 sobre la capacidad del parqueadero. */
public record OcupacionHoraDTO(int hora, long tickets, double ocupacionPct) {}
