package com.usco.parqueaderos_api.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.usco.parqueaderos_api.common.validation.MaximoBytes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UsuarioDTO {

    private Long id;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Formato de correo inválido")
    @Size(max = 200)
    private String correo;

    /** Nunca sale en una respuesta. Al editar, si no viene se conserva la que había. */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Size(min = 6, max = 100, message = "La password debe tener entre 6 y 100 caracteres")
    @MaximoBytes(72)
    private String password;

    /** Obligatoria para cambiar la contraseña de la propia cuenta. */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String passwordActual;

    @NotNull(message = "La persona es obligatoria")
    private Long personaId;
    private String personaNombre;
    private String personaDocumento;

    @NotNull(message = "El estado es obligatorio")
    private Long estadoId;
    private String estadoNombre;

    private Long empresaId;
    private String empresaNombre;

    private Boolean confirmado;

    private LocalDateTime fechaCreacion;
}
