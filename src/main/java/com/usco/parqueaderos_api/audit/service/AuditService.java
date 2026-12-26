package com.usco.parqueaderos_api.audit.service;

import com.usco.parqueaderos_api.audit.context.AuditContext;
import com.usco.parqueaderos_api.audit.context.AuditContextHolder;
import com.usco.parqueaderos_api.audit.entity.AuditLog;
import com.usco.parqueaderos_api.audit.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.annotation.JsonFilter;
import tools.jackson.databind.ser.std.SimpleBeanPropertyFilter;
import tools.jackson.databind.ser.std.SimpleFilterProvider;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;

/** Escribe la auditoría en su propia transacción: lo que falla y se deshace también queda anotado. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repository;
    private static final String SIN_SECRETOS = "sinSecretos";
    private static final int MAXIMO_MOTIVO = 500, MAXIMO_NAVEGADOR = 300, MAXIMO_ENDPOINT = 200, MAXIMO_IP = 45;

    @JsonFilter(SIN_SECRETOS)
    private interface SinSecretos {}

    private final JsonMapper jsonMapper = JsonMapper.builderWithJackson2Defaults()
            .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
            .addMixIn(Object.class, SinSecretos.class)
            .filterProvider(new SimpleFilterProvider().addFilter(SIN_SECRETOS,
                    SimpleBeanPropertyFilter.serializeAllExcept(
                            "password", "passwordActual", "passwordNuevo", "passwordHash", "pinCodigo", "pinExpiracion", "token",
                            "accessToken", "refreshToken", "passwordAccesoCifrado")))
            .build();

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String tabla, Long registroId, String accion,
                    Object antes, Object despues, Long empresaId) {
        log(tabla, registroId, accion, antes, despues, empresaId, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String tabla, Long registroId, String accion,
                    Object antes, Object despues, Long empresaId, String motivoOverride) {
        AuditContext ctx = AuditContextHolder.get();
        AuditLog row = AuditLog.builder()
                .tabla(tabla)
                .registroId(registroId)
                .accion(accion)
                .usuarioId(ctx != null ? ctx.getUsuarioId() : null)
                .empresaId(empresaId)
                .origen(ctx != null && ctx.getOrigen() != null ? ctx.getOrigen() : "HTTP")
                .motivo(hasta(MAXIMO_MOTIVO, motivoOverride != null
                        ? motivoOverride
                        : (ctx != null ? ctx.getMotivo() : null)))
                .valoresAntes(toJson(antes))
                .valoresDespues(toJson(despues))
                .requestId(ctx != null ? ctx.getRequestId() : null)
                .endpoint(ctx != null ? hasta(MAXIMO_ENDPOINT, ctx.getEndpoint()) : null)
                .ip(ctx != null ? hasta(MAXIMO_IP, ctx.getIp()) : null)
                .userAgent(ctx != null ? hasta(MAXIMO_NAVEGADOR, ctx.getUserAgent()) : null)
                .fechaHora(LocalDateTime.now())
                .build();
        repository.save(row);
    }

    /** Estos textos los pone quien llama: si uno no cupiera en su columna, el cambio quedaría sin rastro. */
    private static String hasta(int maximo, String texto) {
        return texto == null || texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }

    private String toJson(Object o) {
        if (o == null) return null;
        try {
            return jsonMapper.writeValueAsString(o);
        } catch (Exception e) {
            log.warn("Audit: no se pudo serializar a JSON ({}): {}",
                    o.getClass().getSimpleName(), e.getMessage());
            return "{\"_serialization_error\":\"" + e.getMessage().replace("\"", "'") + "\"}";
        }
    }
}
