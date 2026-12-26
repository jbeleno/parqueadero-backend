package com.usco.parqueaderos_api.billing.entity;

import com.usco.parqueaderos_api.common.entity.BaseEntity;
import jakarta.persistence.*;
import jakarta.persistence.Column;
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

    /** Cuándo contó como cobrado un pago que después dejó de estarlo. Si se recupera, sigue en el cierre de ese día. */
    @Column(name = "cobrado_en")
    private LocalDateTime cobradoEn;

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

    // El nombre de quien cobró en ese momento, para que el reporte de caja no cambie con la persona.
    @Column(name = "operador_nombre_snapshot", length = 200)
    private String operadorNombreSnapshot;

    @Column(name = "referencia_externa", length = 200)
    private String referenciaExterna;
    @Column(columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "entidad_emisora", length = 100)
    private String entidadEmisora;
    @Column(name = "ultimos_4_digitos_tarjeta", length = 4)
    private String ultimos4DigitosTarjeta;
    @Column(name = "codigo_autorizacion", length = 50)
    private String codigoAutorizacion;
    @Column(name = "archivo_comprobante_url", length = 500)
    private String archivoComprobanteUrl;

    public boolean esEfectivoCobrado() {
        return "EFECTIVO".equals(metodo) && COMPLETADO.equals(estado);
    }

    /** El dinero cuenta el día en que se confirma por primera vez: así entra en ese cierre, y en uno solo. */
    public void pasarA(String nuevo) {
        if (nuevo.equals(estado)) return;
        if (COMPLETADO.equals(estado) && cobradoEn == null) cobradoEn = fechaHora;
        if (COMPLETADO.equals(nuevo) && cobradoEn == null) fechaHora = LocalDateTime.now();
        estado = nuevo;
    }
}
