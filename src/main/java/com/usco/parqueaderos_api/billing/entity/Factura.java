package com.usco.parqueaderos_api.billing.entity;

import com.usco.parqueaderos_api.common.entity.BaseEntity;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "factura")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class Factura extends BaseEntity {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String PAGADA = "PAGADA";
    public static final String ANULADA = "ANULADA";
    /** Diferencia en pesos que se da por redondeo. */
    public static final double TOLERANCIA = 0.01;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parqueadero_id", nullable = false)
    private Parqueadero parqueadero;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehiculo_id", nullable = false)
    private Vehiculo vehiculo;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "valor_total", nullable = false)
    private Double valorTotal;

    @Column(length = 50)
    private String estado; // PENDIENTE, PAGADA, ANULADA

    /** Base imponible (sin IVA). Solo se setea si la tarifa aplicaba IVA. NULL = no aplica. */
    @Column(name = "base_imponible")
    private Double baseImponible;

    /** Monto de IVA cobrado. NULL = no aplica. */
    @Column(name = "iva_monto")
    private Double ivaMonto;

    /** Porcentaje de IVA usado al calcular. NULL si no aplica. */
    @Column(name = "iva_porcentaje")
    private Double ivaPorcentaje;

    /** Origen de la factura: MANUAL (POST /api/facturas), AUTO (listener al cerrar ticket), BACKFILL_xxx. */
    @Column(length = 50)
    private String origen = "MANUAL";

    /** La resolución con la que se numeró. Vacía si la factura salió sin numerar. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolucion_dian_id")
    private ResolucionDian resolucionDian;

    /** AUTO: quien cerró el ticket. MANUAL: quien facturó. BACKFILL: quien lo ejecutó. Vacío en las más antiguas. */
    @Column(name = "emitido_por_usuario_id")
    private Long emitidoPorUsuarioId;

    // Copias del momento de emitir: la factura no cambia si después cambian el cliente o la placa.
    @Column(name = "cliente_nombre_snapshot", length = 200)
    private String clienteNombreSnapshot;
    @Column(name = "cliente_documento_snapshot", length = 50)
    private String clienteDocumentoSnapshot;
    @Column(name = "placa_snapshot", length = 20)
    private String placaSnapshot;
    @Column(name = "emitido_por_nombre_snapshot", length = 200)
    private String emitidoPorNombreSnapshot;

    @Column(name = "fecha_vencimiento")
    private LocalDate fechaVencimiento;
    @Column(columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "numero_factura", length = 50)
    private String numeroFactura;
    @Column(length = 20)
    private String prefijo;
    @Column
    private Long consecutivo;
    @Column(length = 200)
    private String cufe;
    @Column(precision = 14, scale = 2)
    private BigDecimal subtotal;
    @Column(name = "descuento_aplicado", precision = 14, scale = 2)
    private BigDecimal descuentoAplicado;
    @Column(name = "valor_total_letras", columnDefinition = "TEXT")
    private String valorTotalLetras;
    @Column(name = "email_destinatario", length = 200)
    private String emailDestinatario;
    @Column(name = "fecha_envio_email")
    private LocalDateTime fechaEnvioEmail;
    @Column(name = "archivo_pdf_url", length = 500)
    private String archivoPdfUrl;

    /** Prefijo y consecutivo de la resolución, o null si salió sin numerar. */
    public String numero() {
        return consecutivo == null ? null : (prefijo == null ? "" : prefijo) + consecutivo;
    }

    public boolean esAutomaticaPendiente() {
        return "AUTO".equals(origen) && PENDIENTE.equals(estado);
    }
}
