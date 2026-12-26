package com.usco.parqueaderos_api.audit.context;

import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.web.PeticionHttp;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Deja a mano de la auditoría quién hace la petición, desde dónde y con qué motivo. */
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 50)
@RequiredArgsConstructor
public class AuditContextFilter extends OncePerRequestFilter {

    public static final String HEADER_MOTIVO = "X-Motivo-Operacion";

    private final ControlAcceso acceso;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        AuditContext ctx = AuditContext.builder()
                .usuarioId(acceso.miUsuarioIdSiHay())
                .origen("HTTP")
                .motivo(req.getHeader(HEADER_MOTIVO))
                .requestId(PeticionHttp.id())
                .endpoint(req.getMethod() + " " + req.getRequestURI())
                .ip(PeticionHttp.ip(req))
                .userAgent(req.getHeader("User-Agent"))
                .build();
        AuditContextHolder.set(ctx);
        try {
            chain.doFilter(req, res);
        } finally {
            AuditContextHolder.clear();
        }
    }
}
