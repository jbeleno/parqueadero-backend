package com.usco.parqueaderos_api.catalog.empresa.controller;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.empresa.entity.EmpresaMetodoPago;
import com.usco.parqueaderos_api.catalog.empresa.entity.EstadoCaja;
import com.usco.parqueaderos_api.catalog.empresa.entity.EstadoFactura;
import com.usco.parqueaderos_api.catalog.empresa.entity.EstadoPago;
import com.usco.parqueaderos_api.catalog.empresa.entity.EstadoSuscripcion;
import com.usco.parqueaderos_api.catalog.empresa.entity.EstadoTicket;
import com.usco.parqueaderos_api.catalog.empresa.entity.OpcionEmpresa;
import com.usco.parqueaderos_api.catalog.empresa.entity.OrigenFactura;
import com.usco.parqueaderos_api.catalog.empresa.entity.TipoDescuentoConvenio;
import com.usco.parqueaderos_api.catalog.empresa.entity.TipoMovimientoCaja;
import com.usco.parqueaderos_api.catalog.empresa.entity.TipoMovimientoSaldo;
import com.usco.parqueaderos_api.catalog.empresa.entity.TipoResolucionDian;
import com.usco.parqueaderos_api.catalog.empresa.repository.EmpresaMetodoPagoRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.EstadoCajaRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.EstadoFacturaRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.EstadoPagoRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.EstadoSuscripcionRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.EstadoTicketRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.OpcionEmpresaRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.OrigenFacturaRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.TipoDescuentoConvenioRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.TipoMovimientoCajaRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.TipoMovimientoSaldoRepository;
import com.usco.parqueaderos_api.catalog.empresa.repository.TipoResolucionDianRepository;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Los catálogos propios de la empresa de quien pregunta. */
@RestController
@RequestMapping("/api/catalogos/empresa")
@RequiredArgsConstructor
public class CatalogoEmpresaController {

    private final EmpresaMetodoPagoRepository metodoPagoRepo;
    private final EstadoTicketRepository estadoTicketRepo;
    private final EstadoFacturaRepository estadoFacturaRepo;
    private final EstadoPagoRepository estadoPagoRepo;
    private final EstadoSuscripcionRepository estadoSuscripcionRepo;
    private final EstadoCajaRepository estadoCajaRepo;
    private final TipoMovimientoCajaRepository tipoMovimientoCajaRepo;
    private final TipoMovimientoSaldoRepository tipoMovimientoSaldoRepo;
    private final TipoDescuentoConvenioRepository tipoDescuentoConvenioRepo;
    private final OrigenFacturaRepository origenFacturaRepo;
    private final TipoResolucionDianRepository tipoResolucionDianRepo;
    private final ControlAcceso acceso;

    @GetMapping("/metodos-pago")
    public ResponseEntity<ApiResponse<List<EmpresaMetodoPago>>> metodosPago() {
        return opciones(metodoPagoRepo, "Metodos de pago");
    }

    @GetMapping("/estados-ticket")
    public ResponseEntity<ApiResponse<List<EstadoTicket>>> estadosTicket() {
        return opciones(estadoTicketRepo, "Estados de ticket");
    }

    @GetMapping("/estados-factura")
    public ResponseEntity<ApiResponse<List<EstadoFactura>>> estadosFactura() {
        return opciones(estadoFacturaRepo, "Estados de factura");
    }

    @GetMapping("/estados-pago")
    public ResponseEntity<ApiResponse<List<EstadoPago>>> estadosPago() {
        return opciones(estadoPagoRepo, "Estados de pago");
    }

    @GetMapping("/estados-suscripcion")
    public ResponseEntity<ApiResponse<List<EstadoSuscripcion>>> estadosSuscripcion() {
        return opciones(estadoSuscripcionRepo, "Estados de suscripcion");
    }

    @GetMapping("/estados-caja")
    public ResponseEntity<ApiResponse<List<EstadoCaja>>> estadosCaja() {
        return opciones(estadoCajaRepo, "Estados de caja");
    }

    @GetMapping("/tipos-movimiento-caja")
    public ResponseEntity<ApiResponse<List<TipoMovimientoCaja>>> tiposMovCaja() {
        return opciones(tipoMovimientoCajaRepo, "Tipos de movimiento de caja");
    }

    @GetMapping("/tipos-movimiento-saldo")
    public ResponseEntity<ApiResponse<List<TipoMovimientoSaldo>>> tiposMovSaldo() {
        return opciones(tipoMovimientoSaldoRepo, "Tipos de movimiento de saldo");
    }

    @GetMapping("/tipos-descuento-convenio")
    public ResponseEntity<ApiResponse<List<TipoDescuentoConvenio>>> tiposDescConvenio() {
        return opciones(tipoDescuentoConvenioRepo, "Tipos de descuento de convenio");
    }

    @GetMapping("/origenes-factura")
    public ResponseEntity<ApiResponse<List<OrigenFactura>>> origenesFactura() {
        return opciones(origenFacturaRepo, "Origenes de factura");
    }

    @GetMapping("/tipos-resolucion-dian")
    public ResponseEntity<ApiResponse<List<TipoResolucionDian>>> tiposResolucionDian() {
        return opciones(tipoResolucionDianRepo, "Tipos de resolucion DIAN");
    }

    private <T extends OpcionEmpresa> ResponseEntity<ApiResponse<List<T>>> opciones(
            OpcionEmpresaRepository<T> repositorio, String mensaje) {
        Long empresaId = acceso.miEmpresaId();
        if (empresaId == null) throw new AccessDeniedException("Usuario sin empresa asociada");
        return ResponseEntity.ok(ApiResponse.ok(
                repositorio.findByEmpresaIdAndActivoTrueOrderByOrdenDisplayAsc(empresaId), mensaje));
    }
}
