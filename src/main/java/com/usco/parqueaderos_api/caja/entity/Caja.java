package com.usco.parqueaderos_api.caja.entity;

import com.usco.parqueaderos_api.common.entity.BaseEntity;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.user.entity.Usuario;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * El turno de una persona en la caja: abre con un fondo, suma los cobros en efectivo y se cierra contando el cajón.
 * Una persona tiene una sola abierta a la vez.
 */
@Entity
@Table(name = "caja")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class Caja extends BaseEntity {

    public static final String ABIERTA = "ABIERTA";
    public static final String CERRADA = "CERRADA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parqueadero_id", nullable = false)
    private Parqueadero parqueadero;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(length = 100)
    private String nombre;

    @Column(name = "fondo_inicial", nullable = false)
    private Double fondoInicial;

    @Column(name = "saldo_calculado", nullable = false)
    private Double saldoCalculado;

    @Column(name = "saldo_contado")
    private Double saldoContado;

    @Column
    private Double diferencia;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(name = "abierta_en", nullable = false)
    private LocalDateTime abiertaEn = LocalDateTime.now();

    @Column(name = "cerrada_en")
    private LocalDateTime cerradaEn;

    @Column(name = "observaciones_apertura", columnDefinition = "TEXT")
    private String observacionesApertura;

    @Column(name = "observaciones_cierre", columnDefinition = "TEXT")
    private String observacionesCierre;
}
