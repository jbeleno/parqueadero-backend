package com.usco.parqueaderos_api.placa.dto;

import com.usco.parqueaderos_api.placa.entity.PlacaEspecial;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PlacaEspecialDTO(Long id, Long parqueaderoId, String placa, PlacaEspecial.Tipo tipo, String motivo,
                               LocalDate vigenteHasta, LocalDateTime creadaEn, Long creadaPorUsuarioId) {

    public static PlacaEspecialDTO de(PlacaEspecial especial) {
        return new PlacaEspecialDTO(especial.getId(), especial.getParqueadero().getId(), especial.getPlaca(),
                especial.getTipo(), especial.getMotivo(), especial.getVigenteHasta(), especial.getCreadaEn(),
                especial.getCreadaPorUsuarioId());
    }
}
