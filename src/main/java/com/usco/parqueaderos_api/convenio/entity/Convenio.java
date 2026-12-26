package com.usco.parqueaderos_api.convenio.entity;

import com.usco.parqueaderos_api.common.entity.BaseEntity;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Descuento de un comercio vecino a quien compra en él: un monto fijo, un porcentaje o unos minutos gratis. */
@Entity
@Table(name = "convenio")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class Convenio extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parqueadero_id", nullable = false)
    private Parqueadero parqueadero;

    @Column(nullable = false, length = 200)
    private String nombreComercio;

    /** NIT u otro id externo del comercio (opcional). */
    @Column(length = 30)
    private String nitComercio;

    /** MONTO_FIJO | PORCENTAJE | MINUTOS_GRATIS */
    @Column(nullable = false, length = 30)
    private String tipoDescuento;

    /** Solo si tipoDescuento = MONTO_FIJO. */
    @Column(name = "valor_descuento")
    private Double valorDescuento;

    /** Solo si tipoDescuento = PORCENTAJE. */
    @Column(name = "porcentaje_descuento")
    private Double porcentajeDescuento;

    /** Solo si tipoDescuento = MINUTOS_GRATIS. */
    @Column(name = "minutos_gratis")
    private Integer minutosGratis;

    /** Compra minima requerida para que el descuento aplique. NULL = sin minimo. */
    @Column(name = "monto_minimo_compra")
    private Double montoMinimoCompra;

    @Column(name = "fecha_inicio_vigencia")
    private LocalDateTime fechaInicioVigencia;

    @Column(name = "fecha_fin_vigencia")
    private LocalDateTime fechaFinVigencia;

    @Column(nullable = false)
    private Boolean activo = true;

    @Column(name = "creado_por_usuario_id")
    private Long creadoPorUsuarioId;

    @Column(name = "desactivado_por_usuario_id")
    private Long desactivadoPorUsuarioId;

    @Column(name = "desactivado_en")
    private LocalDateTime desactivadoEn;
}
