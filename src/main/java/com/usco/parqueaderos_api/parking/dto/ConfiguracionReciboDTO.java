package com.usco.parqueaderos_api.parking.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Configuracion editable del recibo / ticket de un parqueadero.
 * Todos los campos son opcionales (NULL = no mostrar).
 * Cualquier cambio queda en audit_log con motivo obligatorio.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionReciboDTO {
    /** Resolucion DIAN, multilinea. Ej: "Resolucion No. 1876... Vigencia X meses." */
    private String resolucionDian;
    /** Texto libre al pie (mensaje legal, terminos, etc). */
    private String pieRecibo;
    /** Texto libre al encabezado. */
    private String encabezadoRecibo;
    /** Una linea de regimen tributario. */
    private String regimenTributario;
    /** URL absoluta del logo (img). */
    private String logoUrl;
    /** Póliza de responsabilidad civil. Esta y las dos siguientes salen en el recibo de ingreso. */
    @Size(max = 100, message = "polizaNumero max 100 caracteres")
    private String polizaNumero;
    @Size(max = 200, message = "polizaAseguradora max 200 caracteres")
    private String polizaAseguradora;
    /** Dónde y cómo reclama el cliente por daños o pérdidas. */
    @Size(max = 1000, message = "reclamaciones max 1000 caracteres")
    private String reclamaciones;
}
