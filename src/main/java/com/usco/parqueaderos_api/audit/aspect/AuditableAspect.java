package com.usco.parqueaderos_api.audit.aspect;

import com.usco.parqueaderos_api.audit.context.AuditContextHolder;
import com.usco.parqueaderos_api.audit.service.AuditService;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.validation.MotivoValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Anota en {@code audit_log} cada llamada a un método {@link Auditable}, también la que falla. Va por fuera de la
 * transacción: cuando anota un cambio, el cambio ya está guardado.
 */
@Slf4j
@Aspect
@Component
@Order(50)
@RequiredArgsConstructor
public class AuditableAspect {

    private final AuditService auditService;
    private final EmpresaAuditada empresas;

    @Around("@annotation(anotacion)")
    public Object auditar(ProceedingJoinPoint llamada, Auditable anotacion) throws Throwable {
        if (anotacion.requiereMotivo()) exigirMotivo();
        Object peticion = argumentos(llamada.getArgs());
        Object resultado;
        try {
            resultado = llamada.proceed();
        } catch (Throwable fallo) {
            sinRomper(anotacion, () -> auditService.log(anotacion.tabla(), null, anotacion.accion() + "_FALLIDO",
                    peticion, null, empresas.de(null), "Excepcion: " + fallo.getClass().getSimpleName()));
            throw fallo;
        }
        sinRomper(anotacion, () -> auditService.log(anotacion.tabla(), EmpresaAuditada.propiedad(resultado, "id"),
                anotacion.accion(), "CREATE".equals(anotacion.accion()) ? null : peticion, resultado, empresas.de(resultado)));
        return resultado;
    }

    private static void exigirMotivo() {
        String motivo = AuditContextHolder.get() == null ? null : AuditContextHolder.get().getMotivo();
        if (motivo == null || motivo.trim().length() < MotivoValidator.DEFAULT_MIN_CHARS) {
            throw new BusinessException("Esta operacion requiere motivo (header X-Motivo-Operacion, min 10 chars)",
                    "ERR_MOTIVO_OBLIGATORIO");
        }
    }

    private static void sinRomper(Auditable anotacion, Runnable registro) {
        try {
            registro.run();
        } catch (RuntimeException e) {
            log.warn("No se pudo auditar {} de {}", anotacion.accion(), anotacion.tabla(), e);
        }
    }

    private static Object argumentos(Object[] args) {
        return switch (args.length) {
            case 0 -> null;
            case 1 -> args[0];
            default -> Arrays.asList(args);
        };
    }
}
