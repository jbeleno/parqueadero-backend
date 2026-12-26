package com.usco.parqueaderos_api.subscription.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class AbonarSaldoRequest {

    @NotNull
    @Schema(example = "8")
    private Long vehiculoId;

    @NotNull
    @Schema(example = "1")
    private Long parqueaderoId;

    @NotNull
    @Schema(example = "3")
    private Long tarifaId;  // Si no hay suscripcion ABONO_PREPAGO activa, se crea con esta tarifa

    @NotNull
    @Positive
    @Schema(example = "50000")
    private Double monto;
}
