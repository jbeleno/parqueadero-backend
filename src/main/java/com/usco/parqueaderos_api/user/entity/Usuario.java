package com.usco.parqueaderos_api.user.entity;

import java.time.Instant;
import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.parking.entity.Empresa;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuario")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 200)
    private String correo;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estado_id", nullable = false)
    private Estado estado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "persona_id", nullable = false)
    private Persona persona;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    // --- Auth fields ---
    @Column(nullable = false)
    private Boolean confirmado = false;

    @Column(name = "pin_codigo", length = 100)
    private String pinCodigo;

    @Column(name = "pin_expiracion")
    private LocalDateTime pinExpiracion;

    @Column(name = "pin_intentos")
    private Integer pinIntentos;

    /** Los tokens firmados antes no valen. */
    @Column(name = "clave_cambiada_en")
    private Instant claveCambiadaEn;

    @Column(name = "intentos_fallidos", nullable = false)
    private Integer intentosFallidos = 0;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    @Column(name = "archivado_en")
    private LocalDateTime archivadoEn;

    @Column(name = "archivado_por_usuario_id")
    private Long archivadoPorUsuarioId;

    public void desbloquear() {
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    /** Una cuenta INACTIVA o ARCHIVADA no abre sesión ni mantiene la que tenía. */
    public boolean puedeEntrar() {
        String nombre = estado == null ? null : estado.getNombre();
        return !"INACTIVO".equalsIgnoreCase(nombre) && !"ARCHIVADO".equalsIgnoreCase(nombre);
    }
}
