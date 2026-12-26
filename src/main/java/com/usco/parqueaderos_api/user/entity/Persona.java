package com.usco.parqueaderos_api.user.entity;

import com.usco.parqueaderos_api.common.entity.BaseEntity;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "persona")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class Persona extends BaseEntity {

    /** La persona a cuyo nombre quedan los vehículos que una cámara ve por primera vez. */
    public static final String DOCUMENTO_INVITADO = "SISTEMA_INVITADO";


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String apellido;

    @Column(length = 20)
    private String telefono;

    @Column(name = "tipo_documento", length = 50)
    private String tipoDocumento;

    @Column(name = "numero_documento", length = 50)
    private String numeroDocumento;

    @Column(name = "archivado_en")
    private LocalDateTime archivadoEn;

    @Column(name = "archivado_por_usuario_id")
    private Long archivadoPorUsuarioId;

    @Column(name = "segundo_nombre", length = 100)
    private String segundoNombre;
    @Column(name = "segundo_apellido", length = 100)
    private String segundoApellido;
    @Column(length = 200)
    private String correo;
    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;
    @Column(name = "genero_id")
    private Long generoId;
    @Column(name = "tipo_documento_id")
    private Long tipoDocumentoId;
    @Column(length = 300)
    private String direccion;
    @Column(name = "ciudad_id")
    private Long ciudadId;

    @Column(name = "digito_verificacion", length = 2)
    private String digitoVerificacion;
    @Column(name = "email_secundario", length = 200)
    private String emailSecundario;
    @Column(name = "telefono_secundario", length = 20)
    private String telefonoSecundario;
    @Column(name = "nacionalidad_pais_id")
    private Long nacionalidadPaisId;
    @Column(name = "estado_civil_id")
    private Long estadoCivilId;
    @Column(name = "foto_url", length = 500)
    private String fotoUrl;
    @Column(length = 150)
    private String ocupacion;
    @Column(columnDefinition = "TEXT")
    private String observaciones;

    public String nombreCompleto() {
        return (nombre.trim() + " " + apellido.trim()).trim();
    }

    /** Con el documento de los invitados se vería lo de todos los vehículos que entran sin registrar. */
    public static void exigirDocumentoPermitido(String documento) {
        if (documento != null && documento.strip().equalsIgnoreCase(DOCUMENTO_INVITADO)) {
            throw new BusinessException("Ese número de documento está reservado", "ERR_DOCUMENTO_RESERVADO");
        }
    }
}
