package com.usco.parqueaderos_api.config.entity;

import com.usco.parqueaderos_api.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Regla de una empresa para un campo de un formulario. */
@Entity
@Table(name = "empresa_validacion_campo", uniqueConstraints = {
    @UniqueConstraint(name = "uq_emp_validacion", columnNames = {"empresa_id", "entidad", "campo"})
})
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class EmpresaValidacionCampo extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(nullable = false, length = 80)
    private String entidad;

    @Column(nullable = false, length = 80)
    private String campo;

    @Column(nullable = false)
    private Boolean requerido = false;

    @Column(name = "longitud_min")
    private Integer longitudMin;

    @Column(name = "longitud_max")
    private Integer longitudMax;

    @Column(name = "valor_min")
    private BigDecimal valorMin;

    @Column(name = "valor_max")
    private BigDecimal valorMax;

    @Column(columnDefinition = "TEXT")
    private String regex;

    @Column(name = "mensaje_error", length = 500)
    private String mensajeError;

    @Column(nullable = false)
    private Boolean activa = true;

    @Column(name = "actualizado_por_usuario_id")
    private Long actualizadoPorUsuarioId;
}
