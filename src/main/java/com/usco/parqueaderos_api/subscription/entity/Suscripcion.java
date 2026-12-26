package com.usco.parqueaderos_api.subscription.entity;

import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mensualidad, pase de un día o saldo prepago de un vehículo en un parqueadero.
 * Una sola activa de cada tipo por vehículo y parqueadero.
 */
@Entity
@Table(name = "suscripcion")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Suscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehiculo_id", nullable = false)
    private Vehiculo vehiculo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parqueadero_id", nullable = false)
    private Parqueadero parqueadero;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tarifa_id", nullable = false)
    private Tarifa tarifa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoSuscripcion tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSuscripcion estado;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDateTime fechaFin;

    /** Monto pagado al comprar la suscripcion. Congelado: si despues cambia el precio, este no se afecta. */
    @Column(name = "monto_pagado", nullable = false)
    private Double montoPagado;

    /** Solo para ABONO_PREPAGO. Resto = abonos - consumos. NULL para otros tipos. */
    @Column(name = "saldo_restante")
    private Double saldoRestante;

    /** Punto que nadie más puede ocupar mientras dure. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "punto_parqueo_reservado_id")
    private PuntoParqueo puntoParqueoReservado;

    /** Optimistic lock para evitar race en descuento de saldo. */
    @Version
    @Column
    private Long version = 0L;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    /** Usuario que creo la suscripcion (admin/admin_parq que cobro y emitio). */
    @Column(name = "creado_por_usuario_id")
    private Long creadoPorUsuarioId;

    /** Usuario que la cancelo (NULL si esta vigente o vencio sola). */
    @Column(name = "cancelado_por_usuario_id")
    private Long canceladoPorUsuarioId;

    @Column(name = "cancelado_en")
    private LocalDateTime canceladoEn;

    @Column(name = "numero_contrato", length = 100)
    private String numeroContrato;
    @Column(name = "archivo_contrato_url", length = 500)
    private String archivoContratoUrl;
    @Column(name = "motivo_cancelacion", columnDefinition = "TEXT")
    private String motivoCancelacion;
    @Column(name = "auto_renovar")
    private Boolean autoRenovar;
    @Column(name = "notificar_proximidad_vencimiento")
    private Boolean notificarProximidadVencimiento;
    @Column(name = "descuento_pronto_pago_porcentaje", precision = 5, scale = 2)
    private BigDecimal descuentoProntoPagoPorcentaje;
}
