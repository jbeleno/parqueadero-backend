package com.usco.parqueaderos_api.billing.entity;

import com.usco.parqueaderos_api.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "pago")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class Pago extends BaseEntity {

    public static final String COMPLETADO = "COMPLETADO";
    public static final String PENDIENTE = "PENDIENTE";
    public static final String FALLIDO = "FALLIDO";
    public static final String ANULADO = "ANULADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "factura_id", nullable = false)
    private Factura factura;

    @Column(nullable = false)
    private Double monto;

    @Column(length = 50)
    private String metodo; // EFECTIVO, TARJETA, APP

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(length = 50)
    private String estado; // PENDIENTE, COMPLETADO, FALLIDO, ANULADO

    /** Motivo de anulacion / reverso (chargeback, error operativo, etc). */
    @Column(name = "motivo_anulacion", length = 300)
    private String motivoAnulacion;

    @Column(name = "anulado_en")
    private LocalDateTime anuladoEn;

    @Column(name = "anulado_por_usuario_id")
    private Long anuladoPorUsuarioId;

    /** Usuario que registro el pago (quien apreto "Cobrar"). Critico para cuadre de caja. */
    @Column(name = "creado_por_usuario_id")
    private Long creadoPorUsuarioId;

    // v49 Sprint A: snapshot del nombre del operador que cobro, para que el
    // reporte de caja siga mostrando el nombre correcto si el usuario cambia.
    @Column(name = "operador_nombre_snapshot", length = 200)
    private String operadorNombreSnapshot;

    @jakarta.persistence.Column(name = "referencia_externa", length = 200)
    private String referenciaExterna;
    @jakarta.persistence.Column(columnDefinition = "TEXT")
    private String observaciones;

    // v49 Fase 5 (completar): cols faltantes del plan
    @jakarta.persistence.Column(name = "entidad_emisora", length = 100)
    private String entidadEmisora;
    @jakarta.persistence.Column(name = "ultimos_4_digitos_tarjeta", length = 4)
    private String ultimos4DigitosTarjeta;
    @jakarta.persistence.Column(name = "codigo_autorizacion", length = 50)
    private String codigoAutorizacion;
    @jakarta.persistence.Column(name = "archivo_comprobante_url", length = 500)
    private String archivoComprobanteUrl;

    public boolean esEfectivoCobrado() {
        return "EFECTIVO".equals(metodo) && COMPLETADO.equals(estado);
    }
}
