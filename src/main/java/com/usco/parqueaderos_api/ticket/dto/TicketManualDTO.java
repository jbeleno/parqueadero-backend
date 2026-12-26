package com.usco.parqueaderos_api.ticket.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Entrada escrita por el operador. La placa conocida reutiliza su vehículo; la nueva lo crea, de visitante salvo que venga
 * personaId.
 */
@Data
public class TicketManualDTO {

    @NotNull(message = "El parqueadero es obligatorio")
    @Schema(example = "1")
    private Long parqueaderoId;

    @NotNull(message = "El punto de parqueo es obligatorio")
    @Schema(example = "12")
    private Long puntoParqueoId;

    @NotNull(message = "La tarifa es obligatoria")
    @Schema(example = "3")
    private Long tarifaId;

    @NotNull(message = "El tipo de vehiculo es obligatorio")
    @Schema(example = "1")
    private Long tipoVehiculoId;

    /** Sin placa se inventa una {@code VIS-…}. */
    @Size(max = 20, message = "placa max 20 caracteres")
    @Schema(example = "ABC123")
    private String placa;

    /** Color del vehiculo (opcional, ayuda al cierre). */
    @Size(max = 50, message = "color max 50 caracteres")
    @Schema(example = "Gris")
    private String color;

    /** De quién es el vehículo nuevo. Sin ella entra como visitante. */
    private Long personaId;

    /** Observacion del operario para auditoria (ej: "OCR no lectura, vidrio sucio"). */
    @Size(max = 500, message = "observacion max 500 caracteres")
    @Schema(example = "La cámara no leyó la placa")
    private String observacion;

    /** Lo que el cliente dice que deja dentro del vehículo. Sale en el recibo de ingreso. */
    @Size(max = 500, message = "bienesDeclarados max 500 caracteres")
    @Schema(example = "Un portátil en el baúl")
    private String bienesDeclarados;
}
