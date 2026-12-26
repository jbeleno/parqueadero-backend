package com.usco.parqueaderos_api.parking.entity;

import com.usco.parqueaderos_api.common.entity.Archivable;
import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "empresa")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class Empresa extends BaseEntity implements Archivable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estado_id", nullable = false)
    private Estado estado;

    /**
     * Modo de operacion: FORMAL (DIAN, IVA, factura electronica)
     * o INFORMAL (parqueadero de barrio, sin IVA, recibo simple).
     * Default INFORMAL para compatibilidad con datos existentes.
     */
    @Column(name = "modo_operacion", length = 20)
    private String modoOperacion = "INFORMAL"; // FORMAL | INFORMAL

    /** NIT o documento del responsable. Obligatorio si modoOperacion=FORMAL. */
    @Column(length = 30)
    private String nit;

    @Column(name = "archivado_en")
    private LocalDateTime archivadoEn;

    @Column(name = "archivado_por_usuario_id")
    private Long archivadoPorUsuarioId;

    @Column(name = "tipo_documento_id")
    private Long tipoDocumentoId;
    @Column(name = "regimen_tributario_id")
    private Long regimenTributarioId;
    @Column(name = "moneda_id")
    private Long monedaId;
    @Column(length = 300)
    private String direccion;
    @Column(name = "ciudad_id")
    private Long ciudadId;
    @Column(name = "correo_contacto", length = 200)
    private String correoContacto;
    @Column(name = "telefono_contacto", length = 20)
    private String telefonoContacto;
    @Column(name = "sitio_web", length = 300)
    private String sitioWeb;
    @Column(name = "logo_url", length = 300)
    private String logoUrl;

    // v49 Fase 5 (completar): cols faltantes del plan
    @Column(name = "digito_verificacion", length = 2)
    private String digitoVerificacion;
    @Column(name = "razon_social", length = 300)
    private String razonSocial;
    @Column(name = "nombre_comercial", length = 200)
    private String nombreComercial;
    @Column(name = "representante_legal_persona_id")
    private Long representanteLegalPersonaId;
    @Column(name = "fecha_constitucion")
    private java.time.LocalDate fechaConstitucion;
    @Column(name = "zona_horaria_id")
    private Long zonaHorariaId;
    @Column(name = "email_facturacion", length = 200)
    private String emailFacturacion;
}
