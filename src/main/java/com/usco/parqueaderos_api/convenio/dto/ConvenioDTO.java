package com.usco.parqueaderos_api.convenio.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConvenioDTO {
    private Long id;

    private Long parqueaderoId;

    @NotBlank(message = "nombreComercio es obligatorio")
    @Size(max = 200, message = "nombreComercio max 200 caracteres")
    private String nombreComercio;

    @Size(max = 30, message = "nitComercio max 30 caracteres")
    private String nitComercio;

    /** MONTO_FIJO, PORCENTAJE o MINUTOS_GRATIS. El valor que le toca a cada uno es obligatorio. */
    private String tipoDescuento;
    private Double valorDescuento;
    private Double porcentajeDescuento;
    private Integer minutosGratis;

    @PositiveOrZero(message = "montoMinimoCompra debe ser >= 0")
    private Double montoMinimoCompra;

    private LocalDateTime fechaInicioVigencia;
    private LocalDateTime fechaFinVigencia;
    private Boolean activo;
    private Long creadoPorUsuarioId;
    private String creadoPorUsuarioNombre;
    private Long desactivadoPorUsuarioId;
    private String desactivadoPorUsuarioNombre;
    private LocalDateTime desactivadoEn;

    @JsonIgnore
    @AssertTrue(message = "fechaFinVigencia debe ser posterior a fechaInicioVigencia")
    public boolean isVigenciaValida() {
        if (fechaInicioVigencia == null || fechaFinVigencia == null) return true;
        return fechaFinVigencia.isAfter(fechaInicioVigencia);
    }
}
