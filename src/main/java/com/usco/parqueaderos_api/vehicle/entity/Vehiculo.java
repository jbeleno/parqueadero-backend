package com.usco.parqueaderos_api.vehicle.entity;

import com.usco.parqueaderos_api.catalog.entity.TipoVehiculo;
import com.usco.parqueaderos_api.common.entity.BaseEntity;
import com.usco.parqueaderos_api.user.entity.Persona;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "vehiculo")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class Vehiculo extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "persona_id")
    private Persona persona;

    @Column(nullable = false, unique = true, length = 20)
    private String placa;

    @Column(length = 50)
    private String color;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tipo_vehiculo_id", nullable = false)
    private TipoVehiculo tipoVehiculo;

    /** Soft-delete: false = archivado, no aparece en sugerencias. Default true. */
    @Column
    private Boolean activo = true;

    /** Marca de tiempo del archivado. Null si esta activo. */
    @Column(name = "archivado_en")
    private LocalDateTime archivadoEn;

    /** Marcado por OCR cuando crea vehiculo sin persona registrada. */
    @Column(name = "es_visitante")
    private Boolean esVisitante = false;

    /** Ultima actividad (ticket o reserva). Para limpieza de visitantes inactivos. */
    @Column(name = "ultima_actividad")
    private LocalDateTime ultimaActividad;

    @Column(length = 100)
    private String marca;
    @Column(length = 100)
    private String modelo;
    @Column(name = "anio")
    private Integer anio;
    @Column(name = "placa_pais", length = 2)
    private String placaPais;
    @Column(name = "soat_vence")
    private LocalDate soatVence;
    @Column(name = "tecnomecanica_vence")
    private LocalDate tecnomecanicaVence;
    @Column(columnDefinition = "TEXT")
    private String observaciones;
    @Column(name = "imagen_url", length = 300)
    private String imagenUrl;

    @Column(length = 100)
    private String linea;
    @Column
    private Integer cilindraje;
    @Column(name = "kilometraje_ultimo")
    private Integer kilometrajeUltimo;
    @Column(name = "numero_chasis", length = 50)
    private String numeroChasis;
    @Column(name = "numero_motor", length = 50)
    private String numeroMotor;
    @Column(name = "placa_pais_id")
    private Long placaPaisId;
    @Column(name = "tipo_servicio_id")
    private Long tipoServicioId;
    @Column(name = "color_pintura", length = 50)
    private String colorPintura;

    /** Null si es un visitante sin persona registrada. */
    public Long idPersona() {
        return persona == null ? null : persona.getId();
    }
}
