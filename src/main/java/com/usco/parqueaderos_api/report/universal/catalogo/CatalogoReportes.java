package com.usco.parqueaderos_api.report.universal.catalogo;

import com.usco.parqueaderos_api.auth.service.CurrentUserService;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.report.universal.ReporteSpec;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Los listados exportables y cuáles puede pedir cada rol. */
@Component
@RequiredArgsConstructor
public class CatalogoReportes {

    static final Set<String> ENCARGADOS = Set.of("ADMIN", "SUPER_ADMIN", "ADMIN_PARQUEADERO");
    static final Set<String> OPERADORES = Set.of("ADMIN", "SUPER_ADMIN", "ADMIN_PARQUEADERO", "OPERARIO_CAJA");

    private static final List<ReporteSpec> TODOS =
            Stream.of(ReportesOperacion.TODOS, ReportesDinero.TODOS, ReportesClientes.TODOS)
                    .flatMap(List::stream)
                    .sorted(Comparator.comparing(ReporteSpec::clave))
                    .toList();

    private final CurrentUserService usuario;

    public List<ReporteSpec> disponibles() {
        return TODOS.stream().filter(this::permitido).toList();
    }

    public ReporteSpec exigir(String clave) {
        ReporteSpec reporte = TODOS.stream()
                .filter(r -> r.clave().equalsIgnoreCase(clave))
                .findFirst()
                .orElseThrow(() -> new BusinessException("Reporte no existe: " + clave, "ERR_REPORTE_NO_EXISTE"));
        if (!permitido(reporte)) {
            throw new AccessDeniedException("No tienes rol con acceso a este reporte: " + clave);
        }
        return reporte;
    }

    private boolean permitido(ReporteSpec reporte) {
        return reporte.rolesPermitidos().stream().anyMatch(usuario::hasRole);
    }
}
