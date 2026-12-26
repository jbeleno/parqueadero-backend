package com.usco.parqueaderos_api.device.entity;

import com.usco.parqueaderos_api.catalog.entity.Estado;
import com.usco.parqueaderos_api.catalog.entity.TipoDispositivo;
import com.usco.parqueaderos_api.common.entity.BaseEntity;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.entity.SubSeccion;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.locationtech.jts.geom.Point;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "dispositivo")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class Dispositivo extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tipo_dispositivo_id", nullable = false)
    private TipoDispositivo tipoDispositivo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estado_id", nullable = false)
    private Estado estado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sub_seccion_id")
    private SubSeccion subSeccion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parqueadero_id", nullable = false)
    private Parqueadero parqueadero;

    @Column(name = "url_endpoint", length = 500)
    private String urlEndpoint;

    @Column(columnDefinition = "geometry(Point,4326)")
    private Point coordenada;

    @Column(name = "archivado_en")
    private LocalDateTime archivadoEn;

    @Column(name = "archivado_por_usuario_id")
    private Long archivadoPorUsuarioId;

    @Column(length = 100)
    private String marca;
    @Column(length = 100)
    private String modelo;
    @Column(length = 100)
    private String serial;
    @Column(name = "firmware_version", length = 50)
    private String firmwareVersion;
    @Column(name = "ultima_lectura")
    private LocalDateTime ultimaLectura;

    @Column(name = "mac_address", length = 17)
    private String macAddress;
    @Column(name = "ip_local", length = 45)
    private String ipLocal;
    @Column
    private Integer puerto;
    @Column(name = "fecha_instalacion")
    private LocalDate fechaInstalacion;
    @Column(name = "fecha_ultima_revision")
    private LocalDate fechaUltimaRevision;
    @Column(name = "protocolo_comunicacion", length = 50)
    private String protocoloComunicacion;
    @Column(name = "tipo_acceso_id")
    private Long tipoAccesoId;
}
