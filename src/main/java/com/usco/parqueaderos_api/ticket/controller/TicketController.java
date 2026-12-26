package com.usco.parqueaderos_api.ticket.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.common.dto.Pagina;
import com.usco.parqueaderos_api.ticket.dto.TicketDTO;
import com.usco.parqueaderos_api.ticket.dto.TicketManualDTO;
import com.usco.parqueaderos_api.ticket.service.CambioPuntoService;
import com.usco.parqueaderos_api.ticket.service.EntradaService;
import com.usco.parqueaderos_api.ticket.service.ReciboIngresoService;
import com.usco.parqueaderos_api.ticket.service.SalidaService;
import com.usco.parqueaderos_api.ticket.service.TicketConsultaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Tickets")
@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketConsultaService consultas;
    private final EntradaService entradas;
    private final SalidaService salidas;
    private final CambioPuntoService cambiosDePunto;
    private final ReciboIngresoService reciboIngreso;

    /** Los tickets que ve quien pregunta. */
    @GetMapping
    public ResponseEntity<ApiResponse<List<TicketDTO>>> getAll(@ParameterObject Pagina pagina,
            @RequestParam(required = false) Long parqueaderoId, @RequestParam(required = false) String estado) {
        return Pagina.respuesta(consultas.findAll(parqueaderoId, estado, pagina.porId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<TicketDTO> getById(@PathVariable Long id) {
        return ApiResponse.ok(consultas.findById(id));
    }

    /** El recibo que se entrega al entrar, en texto plano para impresora térmica. */
    @GetMapping(value = "/{id}/recibo-ingreso.txt", produces = "text/plain")
    public ResponseEntity<String> reciboIngreso(@PathVariable Long id) {
        return ResponseEntity.ok()
                .header("Content-Disposition", "inline; filename=ingreso-" + id + ".txt")
                .body(reciboIngreso.generarTxt(id));
    }

    /** Entrada de un vehículo ya registrado. El estado, las fechas y el monto los pone el servidor. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TicketDTO> create(@Valid @RequestBody TicketDTO dto) {
        return ApiResponse.ok(entradas.registrar(dto));
    }

    /** Entrada por placa. Si el vehículo no existe se crea en el momento y, sin placa, entra como visitante. */
    @PostMapping("/manual")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TicketDTO> createManual(@Valid @RequestBody TicketManualDTO dto) {
        return ApiResponse.ok(entradas.registrarManual(dto), "Ticket registrado manualmente");
    }

    /** Cierra o anula un ticket en curso según el estado que se pida; los demás campos no se miran. */
    @PutMapping("/{id}")
    public ApiResponse<TicketDTO> update(@PathVariable Long id, @Valid @RequestBody TicketDTO dto) {
        return ApiResponse.ok(salidas.cambiarEstado(id, dto.getEstado()));
    }

    /** Cobra y cierra un ticket en curso. El monto y la hora los pone el servidor. */
    @PatchMapping("/{id}/salida")
    public ApiResponse<TicketDTO> registrarSalida(@PathVariable Long id) {
        return ApiResponse.ok(salidas.registrarSalida(id), "Salida registrada y monto calculado");
    }

    /** Mueve un ticket en curso a otro punto del mismo parqueadero. */
    @PatchMapping("/{id}/punto")
    public ApiResponse<TicketDTO> cambiarPunto(@PathVariable Long id, @RequestBody CambiarPuntoRequest body) {
        return ApiResponse.ok(cambiosDePunto.cambiar(id, body.puntoParqueoId()), "Ticket movido al nuevo punto");
    }

    public record CambiarPuntoRequest(Long puntoParqueoId) {}

    /** Anula un ticket en curso o cerrado, con su motivo: devuelve el saldo que gastó y anula su factura si nadie la ha pagado. */
    @PatchMapping("/{id}/anular")
    public ApiResponse<TicketDTO> anular(@PathVariable Long id, @RequestBody AnularTicketRequest body) {
        return ApiResponse.ok(salidas.anular(id, body.motivo()), "Ticket anulado");
    }

    public record AnularTicketRequest(String motivo) {}

    /** Borra un ticket. Solo SUPER_ADMIN. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        salidas.eliminar(id);
    }
}
