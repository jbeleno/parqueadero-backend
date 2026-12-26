package com.usco.parqueaderos_api.auth.dto;

import com.usco.parqueaderos_api.common.validation.MaximoBytes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CambiarPasswordRequest {
    @NotBlank(message = "La contraseña actual es obligatoria")
    private String passwordActual;

    @NotBlank(message = "La contraseña nueva es obligatoria")
    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
    @MaximoBytes(72)
    private String passwordNuevo;
}
