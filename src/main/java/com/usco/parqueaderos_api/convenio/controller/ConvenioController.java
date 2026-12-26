package com.usco.parqueaderos_api.convenio.controller;

import com.usco.parqueaderos_api.common.dto.ApiResponse;
import com.usco.parqueaderos_api.convenio.dto.ConvenioDTO;
import com.usco.parqueaderos_api.convenio.dto.ValidacionCompraDTO;
import com.usco.parqueaderos_api.convenio.service.ConvenioService;
import com.usco.parqueaderos_api.convenio.service.ValidacionCompraService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Convenios")
@RestController
@RequestMapping("/api/convenios")
@RequiredArgsConstructor
public class ConvenioController {

    private final ConvenioService convenioService;
    private final ValidacionCompraService validacionService;

    /** Los convenios de un parqueadero, también los que ya no aplican. */
    @GetMapping("/por-parqueadero/{parqueaderoId}")
    public ApiResponse<List<ConvenioDTO>> porParqueadero(@PathVariable Long parqueaderoId) {
        return ApiResponse.ok(convenioService.findByParqueadero(parqueaderoId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ConvenioDTO> crear(@Valid @RequestBody ConvenioDTO dto) {
        return ApiResponse.ok(convenioService.save(dto));
    }

    /** Deja de aplicar un convenio, también a las compras ya validadas que falten por cobrar. */
    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO')")
    public ApiResponse<ConvenioDTO> desactivar(@PathVariable Long id) {
        return ApiResponse.ok(convenioService.desactivar(id));
    }

    /** Apunta la compra en un comercio con convenio: el descuento se aplica al cobrar la salida del ticket. */
    @PostMapping("/validacion-compra")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ValidacionCompraDTO> validarCompra(@RequestBody ValidacionCompraDTO dto) {
        return ApiResponse.ok(validacionService.registrar(dto));
    }
}
