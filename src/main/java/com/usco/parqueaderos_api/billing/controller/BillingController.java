package com.usco.parqueaderos_api.billing.controller;

import com.usco.parqueaderos_api.billing.dto.FacturaDTO;
import com.usco.parqueaderos_api.billing.dto.PagoDTO;
import com.usco.parqueaderos_api.billing.service.FacturaService;
import com.usco.parqueaderos_api.billing.service.LinkPagoService;
import com.usco.parqueaderos_api.billing.service.PagoService;
import com.usco.parqueaderos_api.billing.service.ReciboService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.common.dto.Pagina;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Facturación")
@RestController
@RequiredArgsConstructor
public class BillingController {

    private final FacturaService facturaService;
    private final PagoService pagoService;
    private final ReciboService reciboService;
    private final LinkPagoService linkPagoService;

    /** Las facturas que ve quien pregunta. */
    // ---- Facturas ----
    @GetMapping("/api/facturas")
    public ResponseEntity<ApiResponse<List<FacturaDTO>>> getAllFacturas(@ParameterObject Pagina pagina,
            @RequestParam(required = false) Long parqueaderoId, @RequestParam(required = false) String estado) {
        return Pagina.respuesta(facturaService.findAll(parqueaderoId, estado, pagina.porId()));
    }

    @GetMapping("/api/facturas/{id}")
    public ApiResponse<FacturaDTO> getFacturaById(@PathVariable Long id) {
        return ApiResponse.ok(facturaService.findById(id));
    }

    /** Factura un ticket. La salida ya emite la suya: si existe y está pendiente, devuelve esa. */
    @PostMapping("/api/facturas")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<FacturaDTO> createFactura(@Valid @RequestBody FacturaDTO dto) {
        return ApiResponse.ok(facturaService.save(dto));
    }

    /** Cambia el estado de una factura; los demás campos no se miran. Solo SUPER_ADMIN. */
    @PutMapping("/api/facturas/{id}")
    public ApiResponse<FacturaDTO> updateFactura(@PathVariable Long id, @Valid @RequestBody FacturaDTO dto) {
        return ApiResponse.ok(facturaService.update(id, dto));
    }

    /** Borra una factura. Solo SUPER_ADMIN. */
    @DeleteMapping("/api/facturas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFactura(@PathVariable Long id) {
        facturaService.delete(id);
    }

    /** Los pagos que ve quien pregunta. */
    // ---- Pagos ----
    @GetMapping("/api/pagos")
    public ResponseEntity<ApiResponse<List<PagoDTO>>> getAllPagos(@ParameterObject Pagina pagina,
            @RequestParam(required = false) Long parqueaderoId, @RequestParam(required = false) String estado) {
        return Pagina.respuesta(pagoService.findAll(parqueaderoId, estado, pagina.porId()));
    }

    @GetMapping("/api/pagos/{id}")
    public ApiResponse<PagoDTO> getPagoById(@PathVariable Long id) {
        return ApiResponse.ok(pagoService.findById(id));
    }

    /** Cobra una factura, entera o en partes. Al cubrirla queda PAGADA. La hora la pone el servidor. */
    @PostMapping("/api/pagos")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PagoDTO> createPago(@Valid @RequestBody PagoDTO dto) {
        return ApiResponse.ok(pagoService.save(dto));
    }

    /** Cambia el estado de un pago; los demás campos no se miran. Solo SUPER_ADMIN. */
    @PutMapping("/api/pagos/{id}")
    public ApiResponse<PagoDTO> updatePago(@PathVariable Long id, @Valid @RequestBody PagoDTO dto) {
        return ApiResponse.ok(pagoService.update(id, dto));
    }

    /** Borra un pago. Solo SUPER_ADMIN. */
    @DeleteMapping("/api/pagos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePago(@PathVariable Long id) {
        pagoService.delete(id);
    }

    /** El recibo de una factura, en texto plano para impresora térmica. */
    @GetMapping(value = "/api/facturas/{id}/recibo.txt", produces = "text/plain")
    public ResponseEntity<String> reciboTxt(@PathVariable Long id) {
        return ResponseEntity.ok()
                .header("Content-Disposition", "inline; filename=recibo-" + id + ".txt")
                .body(reciboService.generarTxt(id));
    }

    /** Anula un pago: la factura vuelve a estar pendiente y, si fue en efectivo, sale de la caja abierta. Solo SUPER_ADMIN. */
    @PatchMapping("/api/pagos/{id}/anular")
    public ApiResponse<PagoDTO> anularPago(@PathVariable Long id, @RequestBody AnularPagoRequest req) {
        return ApiResponse.ok(pagoService.anular(id, req.getMotivo()));
    }

    @lombok.Data
    public static class AnularPagoRequest {
        private String motivo;
    }

    /** Un enlace de pago de prueba: todavía no hay pasarela conectada. */
    @PostMapping("/api/pagos/link-pago")
    public ApiResponse<LinkPagoService.LinkPagoResponse> linkPago(@Valid @RequestBody LinkPagoService.LinkPagoRequest req) {
        return ApiResponse.ok(linkPagoService.generar(req.getFacturaId(), req.getMonto()));
    }
}
