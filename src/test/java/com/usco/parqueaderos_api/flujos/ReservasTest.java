package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReservasTest extends ApiTestBase {

    private final LocalDateTime inicio = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.SECONDS);
    private Cuenta cliente;
    private long vehiculo;

    @BeforeEach
    void preparar() throws Exception {
        cliente = cuenta(a.empresa());
        vehiculo = vehiculo(cliente.personaId());
    }

    @Test
    void elClientePideLaReservaYElOperadorLaConfirma() throws Exception {
        Respuesta creada = llamar("POST", "/api/reservas", cliente, reserva(a.punto(), 0, "CONFIRMADA"));
        assertThat(creada.data().path("estado").asString()).isEqualTo("PENDIENTE");
        String ruta = "/api/reservas/" + creada.data().path("id").asLong();

        assertThat(llamar("PUT", ruta, cliente, reserva(a.punto(), 0, "CONFIRMADA")).status()).isEqualTo(403);
        assertThat(llamar("PUT", ruta, root, reserva(a.punto(), 0, "CONFIRMADA")).status()).isEqualTo(200);
        assertThat(llamar("PUT", ruta, cliente, reserva(a.punto(), 0, null)).data().path("estado").asString())
                .as("sin estado se queda como está").isEqualTo("CONFIRMADA");
        assertThat(llamar("PUT", ruta, cliente, reserva(a.punto(), 0, "cancelada")).data().path("estado").asString())
                .isEqualTo("CANCELADA");
    }

    @Test
    void unPuntoNoSeReservaDosVecesALaMismaHora() throws Exception {
        assertThat(aLaVez(() -> llamar("POST", "/api/reservas", cliente, reserva(a.punto(), 0, null)).status()))
                .containsExactly(201, 409);

        assertThat(llamar("POST", "/api/reservas", cliente, reserva(a.punto(), 1, null)).status()).isEqualTo(409);
        assertThat(llamar("POST", "/api/reservas", cliente, reserva(a.punto(), 2, null)).status()).isEqualTo(201);
        assertThat(llamar("POST", "/api/reservas", cliente, reserva(null, 0, null)).status()).isEqualTo(201);
    }

    @Test
    void elPuntoEsDelParqueaderoDeLaReserva() throws Exception {
        assertThat(llamar("POST", "/api/reservas", cliente, reserva(b.punto(), 0, null)).status()).isEqualTo(422);
    }

    @Test
    void elCajeroLeeLaReservaDeSuParqueadero() throws Exception {
        long id = crear("/api/reservas", cliente, reserva(a.punto(), 0, null));

        assertThat(get("/api/reservas/" + id, sinRolUsuario(personal(a, OPERARIO_CAJA))).status()).isEqualTo(200);
    }

    @Test
    void alCambiarDeParqueaderoSueltaElPuntoDelAnterior() throws Exception {
        String ruta = "/api/reservas/" + crear("/api/reservas", cliente, reserva(a.punto(), 0, null));
        Map<String, Object> cambio = reserva(null, 0, null);
        assertThat(llamar("PUT", ruta, cliente, cambio).data().path("puntoParqueoId").asLong())
                .as("en el mismo se queda").isEqualTo(a.punto());

        cambio.put("parqueaderoId", b.parqueadero());
        assertThat(llamar("PUT", ruta, root, cambio).data().path("puntoParqueoId").isNull()).isTrue();
    }

    private Map<String, Object> reserva(Long punto, int horas, String estado) {
        Map<String, Object> dto = new HashMap<>(Map.of("fechaHoraInicio", inicio.plusHours(horas).toString(),
                "fechaHoraFin", inicio.plusHours(horas + 2).toString(), "usuarioId", cliente.id(),
                "parqueaderoId", a.parqueadero(), "vehiculoId", vehiculo));
        dto.put("puntoParqueoId", punto);
        dto.put("estado", estado);
        return dto;
    }
}
