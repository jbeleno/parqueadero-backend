package com.usco.parqueaderos_api.audit.controller;

import com.usco.parqueaderos_api.audit.dto.AuditLogDTO;
import com.usco.parqueaderos_api.audit.service.AuditoriaConsultaService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** El registro de auditoría solo se lee: ningún endpoint lo cambia. */
@RestController
@RequestMapping("/api/admin/audit-log")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','ADMIN_PARQUEADERO','OPERARIO_CAJA')")
public class AuditLogController {

    private final AuditoriaConsultaService consulta;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> buscar(
            @RequestParam(required = false) String tabla,
            @RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) Long empresaId,
            @RequestParam(required = false) String accion,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(200, Math.max(1, size)));
        Page<AuditLogDTO> p = consulta.buscar(tabla, usuarioId, empresaId, accion, desde, hasta, pageable);
        Map<String, Object> body = Map.of(
                "page", p.getNumber(),
                "size", p.getSize(),
                "totalPages", p.getTotalPages(),
                "totalElements", p.getTotalElements(),
                "items", p.getContent()
        );
        return ResponseEntity.ok(ApiResponse.ok(body));
    }

    @GetMapping("/por-registro/{tabla}/{registroId}")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> historiaDeRegistro(
            @PathVariable String tabla, @PathVariable Long registroId) {
        return ResponseEntity.ok(ApiResponse.ok(consulta.historiaDeRegistro(tabla, registroId)));
    }
}
