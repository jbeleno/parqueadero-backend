package com.usco.parqueaderos_api.subscription.dto;

import com.usco.parqueaderos_api.subscription.entity.TipoSuscripcion;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CrearSuscripcionRequest {

    @NotNull
    @Schema(example = "8")
    private Long vehiculoId;

    @NotNull
    @Schema(example = "1")
    private Long parqueaderoId;

    @NotNull
    @Schema(example = "3")
    private Long tarifaId;

    @NotNull
    @Schema(example = "MENSUAL")
    private TipoSuscripcion tipo;

    /** Lo que se paga. En MENSUAL y PASE_DIA es el precio de la tarifa; en ABONO_PREPAGO, el saldo con el que empieza. */
    @NotNull
    @Positive
    @Schema(example = "120000")
    private Double montoPagado;

    /** Punto fijo mientras dure. Solo en MENSUAL y si no lo tiene ya otra suscripción activa. */
    private Long puntoParqueoReservadoId;
}
