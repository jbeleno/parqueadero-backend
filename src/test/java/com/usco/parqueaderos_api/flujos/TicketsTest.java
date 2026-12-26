package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class TicketsTest extends ApiTestBase {

    @Test
    void laFechaElEstadoYElMontoLosPoneElServidor() throws Exception {
        Map<String, Object> entrada = entrada(a.punto(), vehiculo(null));
        entrada.putAll(Map.of("estado", "CERRADO", "montoCalculado", 1, "fechaHoraEntrada", "1970-01-01T00:00:00"));

        Respuesta creado = llamar("POST", "/api/tickets", root, entrada);

        assertThat(creado.data().path("estado").asString()).isEqualTo("EN_CURSO");
        assertThat(creado.data().path("montoCalculado").isNull()).isTrue();
        assertThat(creado.data().path("fechaHoraEntrada").asString()).startsWith(LocalDate.now().toString());

        entrada.put("montoCalculado", 99_999);
        Respuesta cerrado = llamar("PUT", "/api/tickets/" + creado.data().path("id").asLong(), root, entrada);
        assertThat(cerrado.data().path("estado").asString()).isEqualTo("CERRADO");
        assertThat(cerrado.data().path("montoCalculado").asDouble()).isBetween(0.0, 1000.0);
    }

    @Test
    void elTicketGuardaLosDatosDelMomento() throws Exception {
        Cuenta dueno = cuenta(a.empresa());
        long ticket = ticket(a, vehiculo(dueno.personaId()));
        jdbc.update("UPDATE persona SET nombre = 'Otra' WHERE id = ?", dueno.personaId());
        jdbc.update("UPDATE tarifa SET nombre = 'Otra', valor = 9 WHERE id = ?", a.tarifa());

        Respuesta leido = get("/api/tickets/" + ticket, dueno);

        assertThat(leido.data().path("duenoNombreSnapshot").asString()).startsWith("Prueba ");
        assertThat(leido.data().path("tarifaNombreSnapshot").asString()).startsWith("T A-");
        assertThat(leido.data().path("tipoVehiculoSnapshot").asString()).isNotBlank();
        assertThat(leido.data().path("placaSnapshot").asString()).isEqualTo(leido.data().path("vehiculoPlaca").asString());
    }

    @Test
    void unClienteNoMueveTickets() throws Exception {
        Cuenta cliente = cuenta(a.empresa());
        long vehiculo = vehiculo(cliente.personaId());
        assertThat(llamar("POST", "/api/tickets", cliente, entrada(a.punto(), vehiculo)).status()).isEqualTo(403);
        String ruta = "/api/tickets/" + ticket(a, vehiculo);

        assertThat(llamar("PATCH", ruta + "/salida", cliente, null).status()).isEqualTo(403);
        assertThat(pedirEstado(ruta, cliente, "CERRADO").status()).isEqualTo(403);
        assertThat(llamar("PATCH", ruta + "/punto", cliente, Map.of("puntoParqueoId", a.punto())).status()).isEqualTo(403);
        assertThat(get(ruta, cliente).status()).as("pero sí lo ve").isEqualTo(200);
    }

    @Test
    void dosVehiculosNoCabenEnElMismoPunto() throws Exception {
        long uno = vehiculo(null);
        long otro = vehiculo(null);
        AtomicInteger turno = new AtomicInteger();

        assertThat(aLaVez(() -> llamar("POST", "/api/tickets", root,
                entrada(a.punto(), turno.getAndIncrement() == 0 ? uno : otro)).status())).containsExactly(201, 409);
    }

    @Test
    void unVehiculoTieneUnSoloTicketAbiertoPorParqueadero() throws Exception {
        long vehiculo = vehiculo(null);
        ticket(a, vehiculo);

        assertThat(llamar("POST", "/api/tickets", root, entrada(punto(a.subSeccion()), vehiculo)).error())
                .isEqualTo("ERR_TICKET_DUPLICADO");
    }

    @Test
    void unTicketCerradoYaNoCambia() throws Exception {
        String ruta = "/api/tickets/" + ticket(a, vehiculo(null));
        assertThat(pedirEstado(ruta, root, "PERDIDO").status()).isEqualTo(400);
        assertThat(llamar("PATCH", ruta + "/salida", root, null).status()).isEqualTo(200);

        assertThat(pedirEstado(ruta, root, "CERRADO").status()).as("pedir lo que ya es").isEqualTo(200);
        assertThat(pedirEstado(ruta, root, "EN_CURSO").error()).isEqualTo("ERR_INVALID_TRANSITION");
        assertThat(llamar("PATCH", ruta + "/punto", root, Map.of("puntoParqueoId", punto(a.subSeccion()))).error())
                .isEqualTo("ERR_INVALID_TRANSITION");
    }

    @Test
    void elVehiculoSeMueveAOtroPuntoLibreDelMismoParqueadero() throws Exception {
        long libre = punto(a.subSeccion());
        long ocupado = punto(a.subSeccion());
        crear("/api/tickets", root, entrada(ocupado, vehiculo(null)));
        String ruta = "/api/tickets/" + ticket(a, vehiculo(null)) + "/punto";

        assertThat(llamar("PATCH", ruta, root, Map.of("puntoParqueoId", ocupado)).error()).isEqualTo("ERR_POINT_OCCUPIED");
        assertThat(llamar("PATCH", ruta, root, Map.of("puntoParqueoId", b.punto())).error()).isEqualTo("ERR_INVALID_STATE");
        assertThat(llamar("PATCH", ruta, root, Map.of()).error()).isEqualTo("ERR_MISSING_FIELDS");
        assertThat(llamar("PATCH", ruta, root, Map.of("puntoParqueoId", libre)).data().path("puntoParqueoId").asLong())
                .isEqualTo(libre);
        assertThat(llamar("PATCH", ruta, root, Map.of("puntoParqueoId", libre)).status()).as("el mismo punto").isEqualTo(200);
    }

    @Test
    void laEntradaManualCreaAlVisitante() throws Exception {
        Map<String, Object> manual = new HashMap<>(Map.of("parqueaderoId", a.parqueadero(), "puntoParqueoId", a.punto(),
                "tarifaId", a.tarifa(), "tipoVehiculoId", 1));

        Respuesta sinPlaca = llamar("POST", "/api/tickets/manual", root, manual);
        assertThat(sinPlaca.status()).as("%s", sinPlaca.body()).isEqualTo(201);
        assertThat(sinPlaca.data().path("vehiculoPlaca").asString()).startsWith("VIS-");

        String placa = unico();
        manual.putAll(Map.of("puntoParqueoId", punto(a.subSeccion()), "placa", " " + placa.toLowerCase() + " "));
        assertThat(llamar("POST", "/api/tickets/manual", root, manual).data().path("vehiculoPlaca").asString()).isEqualTo(placa);
    }

    @Test
    void unVehiculoConHistorialNoSeBorra() throws Exception {
        long nuevo = vehiculo(null);
        long usado = vehiculo(null);
        ticket(a, usado);

        assertThat(llamar("DELETE", "/api/vehiculos/" + nuevo, root, null).status()).isEqualTo(204);
        assertThat(llamar("DELETE", "/api/vehiculos/" + usado, root, null).error()).isEqualTo("ERR_VEHICULO_CON_HISTORIAL");
        assertThat(llamar("PATCH", "/api/vehiculos/" + usado + "/archivar", root, null).error()).isEqualTo("ERR_VEHICULO_EN_CURSO");
    }

    private Respuesta pedirEstado(String ruta, Cuenta quien, String estado) throws Exception {
        Map<String, Object> ticket = entrada(a.punto(), 1);
        ticket.put("estado", estado);
        return llamar("PUT", ruta, quien, ticket);
    }

    private Map<String, Object> entrada(long punto, long vehiculo) {
        return new HashMap<>(Map.of("vehiculoId", vehiculo, "puntoParqueoId", punto,
                "tarifaId", a.tarifa(), "parqueaderoId", a.parqueadero()));
    }
}
