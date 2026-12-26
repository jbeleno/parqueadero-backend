package com.usco.parqueaderos_api.parking.dto;

import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BusquedaCercana(
        @NotNull(message = "lat es obligatoria")
        @DecimalMin(value = "-90", message = "lat entre -90 y 90") @DecimalMax(value = "90", message = "lat entre -90 y 90")
        @Parameter(description = "Latitud desde la que se busca", example = "2.9273") Double lat,

        @NotNull(message = "lng es obligatoria")
        @DecimalMin(value = "-180", message = "lng entre -180 y 180") @DecimalMax(value = "180", message = "lng entre -180 y 180")
        @Parameter(description = "Longitud desde la que se busca", example = "-75.2819") Double lng,

        @Min(value = 1, message = "radio entre 1 y 50000 metros") @Max(value = 50_000, message = "radio entre 1 y 50000 metros")
        @Parameter(description = "Metros a la redonda; 2000 si no se dice", example = "2000") Integer radio,

        @Parameter(description = "true: solo los que tienen algún punto libre") Boolean conCupo) {

    public BusquedaCercana {
        if (radio == null) radio = 2_000;
        if (conCupo == null) conCupo = false;
    }
}
