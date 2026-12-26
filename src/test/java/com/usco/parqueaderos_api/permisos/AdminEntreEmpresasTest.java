package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Un ADMIN administra su empresa: lo de otra no lo lee ni lo cambia. */
class AdminEntreEmpresasTest extends ApiTestBase {

    private Cuenta adminA, adminB;

    @BeforeEach
    void administradores() throws Exception {
        adminA = cuenta(a.empresa(), ADMIN);
        adminB = cuenta(b.empresa(), ADMIN);
    }

    @Test
    void empresasYParqueaderos() throws Exception {
        soloElDeB("PUT", "/api/empresas/" + b.empresa(), Map.of("nombre", "E " + unico(), "estadoId", 1), 200);
        soloElDeB("PUT", "/api/parqueaderos/" + b.parqueadero(), parqueaderoNuevo(b.empresa(), "P " + unico()), 200);
        soloElDeB("POST", "/api/parqueaderos", parqueaderoNuevo(b.empresa(), "P " + unico()), 201);
        assertThat(llamar("PUT", "/api/parqueaderos/" + a.parqueadero(), adminA,
                parqueaderoNuevo(b.empresa(), "P " + unico())).status()).as("cambiar de empresa").isEqualTo(403);
        soloElDeB("PATCH", "/api/parqueaderos/niveles/" + b.nivel() + "/archivar", null, 200);
        soloElDeB("PATCH", "/api/parqueaderos/" + b.parqueadero() + "/archivar", null, 200);
        soloElDeB("PATCH", "/api/empresas/" + b.empresa() + "/archivar", null, 200);
    }

    @Test
    void caja() throws Exception {
        Cuenta cajero = sinRolUsuario(personal(b, OPERARIO_CAJA));
        long caja = crear("/api/cajas/abrir", cajero, Map.of("parqueaderoId", b.parqueadero(), "fondoInicial", 1000));
        String ruta = "/api/cajas/" + caja;

        soloElDeB("GET", ruta, null, 200);
        soloElDeB("GET", ruta + "/movimientos", null, 200);
        soloElDeB("GET", "/api/cajas/parqueadero/" + b.parqueadero(), null, 200);
        Map<String, Object> monto = Map.of("monto", 100, "motivo", "movimiento de prueba");
        soloElDeB("POST", ruta + "/depositar", monto, 200);
        soloElDeB("POST", ruta + "/retirar", monto, 200);
        soloElDeB("POST", ruta + "/cerrar", Map.of("saldoContado", 1000), 200);
    }

    @Test
    void suscripcionesYSaldos() throws Exception {
        long vehiculo = vehiculo(null);
        Map<String, Object> abono = Map.of("vehiculoId", vehiculo, "parqueaderoId", b.parqueadero(),
                "tarifaId", b.tarifa(), "monto", 500);
        soloElDeB("POST", "/api/saldos/abonar", abono, 200, 201);
        long suscripcion = get("/api/suscripciones/vehiculo/" + vehiculo, root).ids().getFirst();

        assertThat(get("/api/suscripciones/vehiculo/" + vehiculo, adminA).ids()).isEmpty();
        assertThat(get("/api/suscripciones/vehiculo/" + vehiculo, adminB).ids()).containsExactly(suscripcion);
        soloElDeB("GET", "/api/suscripciones/parqueadero/" + b.parqueadero() + "/activas", null, 200);
        soloElDeB("GET", "/api/saldos/suscripcion/" + suscripcion + "/movimientos", null, 200);
        soloElDeB("GET", "/api/suscripciones/" + suscripcion, null, 200);
    }

    @Test
    void reservas() throws Exception {
        Cuenta cliente = cuenta(b.empresa());
        LocalDateTime inicio = LocalDateTime.now().plusDays(1);
        Map<String, Object> dto = Map.of("fechaHoraInicio", inicio.toString(), "fechaHoraFin", inicio.plusHours(2).toString(),
                "usuarioId", cliente.id(), "parqueaderoId", b.parqueadero(), "vehiculoId", vehiculo(cliente.personaId()),
                "estado", "PENDIENTE");
        long reserva = crear("/api/reservas", cliente, dto);

        soloElDeB("POST", "/api/reservas", dto, 201);
        soloElDeB("GET", "/api/reservas/" + reserva, null, 200);
        soloElDeB("PUT", "/api/reservas/" + reserva, dto, 200);
        assertThat(get("/api/reservas", adminA).ids()).doesNotContain(reserva);
        soloElDeB("DELETE", "/api/reservas/" + reserva, null, 200, 204);
    }

    @Test
    void dispositivos() throws Exception {
        Map<String, Object> dispositivo = Map.of("nombre", "D", "tipoDispositivoId", 1,
                "parqueaderoId", b.parqueadero(), "estadoId", 1);
        long id = crear("/api/dispositivos", root, dispositivo);
        soloElDeB("POST", "/api/dispositivos", dispositivo, 201);
        soloElDeB("PUT", "/api/dispositivos/" + id, dispositivo, 200);
    }

    @Test
    void reportes() throws Exception {
        String rango = "?parqueaderoId=" + b.parqueadero() + "&desde=2026-01-01&hasta=2026-01-31";
        String dia = "?parqueaderoId=" + b.parqueadero() + "&fecha=2026-01-01";
        for (String ruta : List.of("facturacion" + rango, "facturacion/por-tipo-vehiculo" + rango,
                "facturacion/por-fuente" + rango, "top-vehiculos" + rango, "operacion/duracion" + rango,
                "operacion/ocupacion-horaria" + dia, "suscripciones/resumen?parqueaderoId=" + b.parqueadero(),
                "comparativa?parqueaderoId=" + b.parqueadero() + "&fechaReferencia=2026-01-15")) {
            soloElDeB("GET", "/api/reportes/" + ruta, null, 200);
        }
        soloElDeB("POST", "/api/reportes/cierre-dia/generar" + dia, null, 200, 201);
        soloElDeB("GET", "/api/reportes/cierre-dia" + dia, null, 200);
    }

    @Test
    void auditoriaYAsignaciones() throws Exception {
        Cuenta cajero = sinRolUsuario(personal(b, OPERARIO_CAJA));
        long caja = crear("/api/cajas/abrir", cajero, Map.of("parqueaderoId", b.parqueadero(), "fondoInicial", 1000));
        String historial = "/api/admin/audit-log/por-registro/caja/" + caja;
        String asignaciones = "/api/admin/asignaciones/usuario/" + cajero.id();

        assertThat(get(historial, adminA).data()).isEmpty();
        assertThat(get(historial, adminB).data()).isNotEmpty();
        assertThat(get(asignaciones, adminA).data()).isEmpty();
        assertThat(get(asignaciones, adminB).data()).hasSize(1);
        assertThat(jdbc.queryForObject("SELECT empresa_id FROM audit_log WHERE tabla = 'caja' AND registro_id = ?",
                Long.class, caja)).as("la empresa del cambio").isEqualTo(b.empresa());
    }

    @Test
    void laEstructuraYLasTarifas() throws Exception {
        soloElDeB("GET", "/api/niveles/" + b.nivel(), null, 200);
        soloElDeB("GET", "/api/secciones/" + b.seccion(), null, 200);
        soloElDeB("GET", "/api/sub-secciones/" + b.subSeccion(), null, 200);
        soloElDeB("PATCH", "/api/puntos-parqueo/" + b.punto() + "/archivar", null, 200);
        soloElDeB("PUT", "/api/tarifas/" + b.tarifa(), Map.of("nombre", "T", "valor", 1, "unidad", "HORA",
                "parqueaderoId", b.parqueadero(), "tipoVehiculoId", 1), 200);
    }

    /** El ADMIN de A recibe 403 y el de B uno de los esperados: así el 403 es por la empresa y no por la petición. */
    private void soloElDeB(String metodo, String ruta, Object cuerpo, Integer... esperados) throws Exception {
        assertThat(llamar(metodo, ruta, adminA, cuerpo).status()).as("%s %s con el ADMIN de otra empresa", metodo, ruta)
                .isEqualTo(403);
        Respuesta propia = llamar(metodo, ruta, adminB, cuerpo);
        assertThat(propia.status()).as("%s %s con su ADMIN -> %s", metodo, ruta, propia.body()).isIn((Object[]) esperados);
    }
}
