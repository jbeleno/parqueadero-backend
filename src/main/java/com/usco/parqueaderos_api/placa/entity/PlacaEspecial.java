package com.usco.parqueaderos_api.placa.entity;

import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Una placa a la que ese parqueadero no deja entrar, o a la que no le cobra. Al quitarla de la lista queda el registro. */
@Entity
@Table(name = "placa_especial")
@Getter
@Setter
public class PlacaEspecial {

    public enum Tipo { VETADA, EXENTA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parqueadero_id", nullable = false)
    private Parqueadero parqueadero;

    @Column(nullable = false, length = 20)
    private String placa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Tipo tipo;

    @Column(nullable = false, length = 300)
    private String motivo;

    /** Último día que cuenta; sin él, hasta que alguien la quite. */
    @Column(name = "vigente_hasta")
    private LocalDate vigenteHasta;

    @Column(name = "creada_en", nullable = false)
    private LocalDateTime creadaEn;

    @Column(name = "creada_por_usuario_id", nullable = false)
    private Long creadaPorUsuarioId;

    @Column(name = "retirada_en")
    private LocalDateTime retiradaEn;

    @Column(name = "retirada_por_usuario_id")
    private Long retiradaPorUsuarioId;
}
