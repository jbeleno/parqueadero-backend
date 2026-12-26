package com.usco.parqueaderos_api.placa.dto;

import com.usco.parqueaderos_api.placa.entity.PlacaEspecial;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record NuevaPlacaEspecial(
        @NotBlank(message = "La placa es obligatoria") @Size(max = 20, message = "placa max 20 caracteres")
        @Schema(example = "ABC123") String placa,

        @NotNull(message = "tipo debe ser VETADA o EXENTA") PlacaEspecial.Tipo tipo,

        @NotNull(message = "El motivo es obligatorio")
        @Size(min = 10, max = 300, message = "motivo entre 10 y 300 caracteres")
        @Schema(example = "Se fue tres veces sin pagar") String motivo,

        @FutureOrPresent(message = "vigenteHasta no puede ser una fecha pasada")
        @Schema(description = "Último día que cuenta; sin él, hasta que se quite") LocalDate vigenteHasta) {}
