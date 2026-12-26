package com.usco.parqueaderos_api.vehicle.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class VehiculoDTO {

    private Long id;

    @NotBlank(message = "La placa es obligatoria")
    @Size(max = 20)
    @Schema(example = "ABC123")
    private String placa;

    @Size(max = 50)
    @Schema(example = "Gris")
    private String color;

    @NotNull(message = "El tipo de vehículo es obligatorio")
    @Schema(example = "1")
    private Long tipoVehiculoId;
    private String tipoVehiculoNombre;

    /** De quién es. Vacío en los visitantes. */
    private Long personaId;
    private String personaNombre;
    private String personaDocumento;

    private Boolean activo;
    private Boolean esVisitante;
    private LocalDateTime ultimaActividad;
    private LocalDateTime archivadoEn;
}
