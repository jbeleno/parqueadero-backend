package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReportesPermisosTest extends ApiTestBase {

    private Map<String, Object> rango(Sede sede) {
        return Map.of("parqueaderoId", sede.parqueadero(), "desde", "2020-01-01T00:00:00", "hasta", "2035-01-01T00:00:00");
    }

    @Test
    void unUsuarioNoVeNiEjecutaReportesDeGestion() throws Exception {
        Cuenta yo = cuenta(a.empresa());

        assertThat(get("/api/reportes-parametrizables", yo).status()).isEqualTo(200);
        assertThat(get("/api/reportes-parametrizables", yo).data().size()).isZero();
        assertThat(llamar("POST", "/api/reportes-parametrizables/tickets_por_dia/ejecutar", yo, rango(b)).status())
                .isEqualTo(403);
    }

    @Test
    void elPersonalSoloEjecutaReportesDeSuParqueadero() throws Exception {
        Cuenta operario = personal(a, OPERARIO_CAJA);
        String ruta = "/api/reportes-parametrizables/ocupacion_actual/ejecutar";

        assertThat(llamar("POST", ruta, operario, rango(b)).status()).isEqualTo(403);
        assertThat(llamar("POST", ruta, operario, rango(a)).status()).isEqualTo(200);
    }

    @Test
    void losListadosDelPersonalNoCruzanEmpresas() throws Exception {
        Cuenta encargado = personal(a, ADMIN_PARQUEADERO);
        Cuenta sinAsignacion = cuenta(a.empresa(), OPERARIO_CAJA);
        long deB = vehiculo(cuenta(b.empresa()).personaId());
        long ticketB = ticket(b, deB);

        assertThat(get("/api/reportes/listado/vehiculos", encargado).ids()).doesNotContain(deB);
        assertThat(get("/api/reportes/listado/audit-log?empresaId=" + b.empresa(), encargado).data())
                .allSatisfy(fila -> assertThat(fila.path("endpoint").asString()).isNotEqualTo("POST /api/tickets"));
        assertThat(get("/api/reportes/listado/tickets", sinAsignacion).status()).isEqualTo(200);
        assertThat(get("/api/reportes/listado/tickets", sinAsignacion).ids()).doesNotContain(ticketB);
        assertThat(get("/api/reportes/listado/tickets?empresaId=" + b.empresa(), sinAsignacion).ids()).isEmpty();
    }
}
