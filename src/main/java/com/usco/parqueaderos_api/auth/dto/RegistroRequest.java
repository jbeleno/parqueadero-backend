package com.usco.parqueaderos_api.auth.dto;

import com.usco.parqueaderos_api.common.validation.MaximoBytes;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegistroRequest {
    @NotBlank(message = "El nombre es obligatorio")
    @Schema(example = "Ana")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    @Schema(example = "Rojas")
    private String apellido;

    @Schema(example = "3001234567")
    private String telefono;

    @NotBlank(message = "El tipo de documento es obligatorio")
    @Schema(example = "CC")
    private String tipoDocumento;

    @NotBlank(message = "El número de documento es obligatorio")
    @Schema(example = "1075000000")
    private String numeroDocumento;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Correo inválido")
    @Schema(example = "ana@ejemplo.com")
    private String correo;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
    @MaximoBytes(72)
    @Schema(example = "una-clave-larga")
    private String password;

    private Long empresaId;
}
