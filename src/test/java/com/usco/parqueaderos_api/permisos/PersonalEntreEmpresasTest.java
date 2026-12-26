package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PersonalEntreEmpresasTest extends ApiTestBase {

    @Test
    void lasSuscripcionesDeUnVehiculoSeFiltranPorParqueadero() throws Exception {
        long vehiculo = vehiculo(cuenta(b.empresa()).personaId());
        crear("/api/saldos/abonar", root, Map.of("vehiculoId", vehiculo, "parqueaderoId", b.parqueadero(),
                "tarifaId", b.tarifa(), "monto", 500));
        String ruta = "/api/suscripciones/vehiculo/" + vehiculo;

        assertThat(get(ruta, personal(a, OPERARIO_CAJA)).ids()).isEmpty();
        assertThat(get(ruta, personal(b, OPERARIO_CAJA)).ids()).hasSize(1);
    }

    @Test
    void elAdminDeParqueaderoNoDesarchivaTarifasAjenas() throws Exception {
        llamar("PATCH", "/api/tarifas/" + b.tarifa() + "/archivar?motivo=prueba de archivado", root, null);

        assertThat(llamar("PATCH", "/api/tarifas/" + b.tarifa() + "/desarchivar",
                personal(a, ADMIN_PARQUEADERO), null).status()).isEqualTo(403);
    }

    @Test
    void elAdminDeParqueaderoNoEscribeDispositivosAjenos() throws Exception {
        Cuenta encargado = personal(a, ADMIN_PARQUEADERO);
        Long tipo = jdbc.queryForObject("SELECT min(id) FROM tipo_dispositivo", Long.class);
        if (tipo == null) tipo = crear("/api/tipos-dispositivo", root, Map.of("nombre", "Sensor " + unico()));
        Map<String, Object> enB = Map.of("nombre", "D", "tipoDispositivoId", tipo,
                "parqueaderoId", b.parqueadero(), "estadoId", 1);
        Map<String, Object> enA = Map.of("nombre", "D", "tipoDispositivoId", tipo,
                "parqueaderoId", a.parqueadero(), "estadoId", 1);
        long ajeno = crear("/api/dispositivos", root, enB);

        assertThat(llamar("POST", "/api/dispositivos", encargado, enB).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/dispositivos/" + ajeno, encargado, enA).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/dispositivos", encargado, enA).status()).isEqualTo(201);
        assertThat(get("/api/dispositivos", encargado).status()).isEqualTo(200);
        assertThat(get("/api/dispositivos", cuenta(b.empresa())).status()).as("un cliente").isEqualTo(403);
        assertThat(get("/api/dispositivos/" + ajeno, cuenta(b.empresa())).status()).isEqualTo(403);
    }

    @Test
    void elPersonalNoLeeConveniosAsignacionesNiHistorialAjenos() throws Exception {
        Cuenta encargado = personal(a, ADMIN_PARQUEADERO);
        Cuenta cajeroB = sinRolUsuario(personal(b, OPERARIO_CAJA));
        long caja = crear("/api/cajas/abrir", cajeroB, Map.of("parqueaderoId", b.parqueadero(), "fondoInicial", 1));

        assertThat(get("/api/convenios/por-parqueadero/" + b.parqueadero(), encargado).status()).isEqualTo(403);
        assertThat(get("/api/admin/asignaciones/usuario/" + cajeroB.id(), encargado).status()).isEqualTo(403);
        assertThat(get("/api/admin/audit-log/por-registro/caja/" + caja, encargado).data().size()).isZero();
        assertThat(get("/api/admin/audit-log/por-registro/caja/" + caja, root).data().size()).isPositive();
    }

    @Test
    void elTicketUsaUnPuntoDelMismoParqueadero() throws Exception {
        Cuenta operario = personal(a, OPERARIO_CAJA);
        long vehiculo = vehiculo(null);

        assertThat(llamar("POST", "/api/tickets", operario, Map.of("vehiculoId", vehiculo, "puntoParqueoId", b.punto(),
                "tarifaId", a.tarifa(), "parqueaderoId", a.parqueadero())).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/tickets", operario, Map.of("vehiculoId", vehiculo, "puntoParqueoId", a.punto(),
                "tarifaId", a.tarifa(), "parqueaderoId", a.parqueadero())).status()).isEqualTo(201);
    }

    @Test
    void quitarLaAsignacionValeSinEsperarAQueVenzaElToken() throws Exception {
        Cuenta operario = personal(a, OPERARIO_CAJA);
        String ruta = "/api/tickets/" + ticket(a, vehiculo(null));
        assertThat(get(ruta, operario).status()).isEqualTo(200);

        jdbc.update("UPDATE usuario_parqueadero SET activo = false WHERE usuario_id = ?", operario.id());

        assertThat(get(ruta, operario).status()).isEqualTo(403);
    }
}
