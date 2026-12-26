package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class VehiculosReservasPermisosTest extends ApiTestBase {

    private Map<String, Object> reserva(Sede sede, long usuarioId, long vehiculoId) {
        return new HashMap<>(Map.of("fechaHoraInicio", "2030-01-01T10:00:00", "fechaHoraFin", "2030-01-01T11:00:00",
                "usuarioId", usuarioId, "vehiculoId", vehiculoId, "parqueaderoId", sede.parqueadero()));
    }

    @Test
    void unUsuarioNoTocaVehiculosAjenos() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        Cuenta otro = cuenta(b.empresa());
        long ajeno = vehiculo(otro.personaId());
        long mio = vehiculo(yo.personaId());
        Map<String, Object> cambio = Map.of("placa", unico(), "tipoVehiculoId", 1);

        assertThat(llamar("PUT", "/api/vehiculos/" + ajeno, yo, cambio).status()).isEqualTo(403);
        assertThat(llamar("PATCH", "/api/vehiculos/" + ajeno + "/archivar", yo, null).status()).isEqualTo(403);
        assertThat(llamar("PATCH", "/api/vehiculos/" + ajeno + "/desarchivar", yo, null).status()).isEqualTo(403);
        assertThat(llamar("DELETE", "/api/vehiculos/" + ajeno, yo, null).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/vehiculos", yo,
                Map.of("placa", unico(), "tipoVehiculoId", 1, "personaId", otro.personaId())).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/vehiculos/" + mio, yo,
                Map.of("placa", unico(), "tipoVehiculoId", 1, "personaId", otro.personaId())).status()).isEqualTo(403);
        assertThat(llamar("PATCH", "/api/vehiculos/" + mio + "/archivar", yo, null).status()).isEqualTo(200);
        assertThat(get("/api/vehiculos/" + ajeno, root).data().path("activo").asBoolean()).isTrue();
    }

    @Test
    void elPersonalSoloTocaVehiculosQuePasaronPorSuParqueadero() throws Exception {
        Cuenta operario = personal(a, OPERARIO_CAJA);
        long deB = vehiculo(cuenta(b.empresa()).personaId());
        long deA = vehiculo(cuenta(a.empresa()).personaId());
        ticket(b, deB);
        ticket(a, deA);

        assertThat(llamar("PUT", "/api/vehiculos/" + deB, operario, Map.of("placa", unico(), "tipoVehiculoId", 1))
                .status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/vehiculos/" + deA, operario, Map.of("placa", unico(), "tipoVehiculoId", 1))
                .status()).isEqualTo(200);
    }

    @Test
    void conElCarroDentroSuDuenoNoLeCambiaLaPlaca() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        long mio = vehiculo(yo.personaId());
        String placa = get("/api/vehiculos/" + mio, yo).data().path("placa").asString();
        long ticket = ticket(a, mio);

        assertThat(llamar("PUT", "/api/vehiculos/" + mio, yo, Map.of("placa", unico(), "tipoVehiculoId", 1)).error())
                .isEqualTo("ERR_VEHICULO_EN_CURSO");
        assertThat(llamar("PUT", "/api/vehiculos/" + mio, yo, Map.of("placa", placa, "tipoVehiculoId", 1, "color", "Azul"))
                .status()).isEqualTo(200);

        salida(ticket);
        assertThat(llamar("PUT", "/api/vehiculos/" + mio, yo, Map.of("placa", unico(), "tipoVehiculoId", 1)).status())
                .isEqualTo(200);
    }

    @Test
    void unUsuarioNoTocaReservasAjenas() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        Cuenta otro = cuenta(b.empresa());
        long mio = vehiculo(yo.personaId());
        long ajeno = vehiculo(otro.personaId());
        long reservaAjena = crear("/api/reservas", otro, reserva(b, otro.id(), ajeno));

        assertThat(llamar("PUT", "/api/reservas/" + reservaAjena, yo, reserva(b, otro.id(), ajeno)).status()).isEqualTo(403);
        assertThat(llamar("DELETE", "/api/reservas/" + reservaAjena, yo, null).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/reservas", yo, reserva(a, otro.id(), mio)).status()).isEqualTo(403);
        assertThat(llamar("POST", "/api/reservas", yo, reserva(a, yo.id(), ajeno)).status()).isEqualTo(403);

        long mia = crear("/api/reservas", yo, reserva(a, yo.id(), mio));
        assertThat(get("/api/reservas", yo).ids()).containsExactly(mia);
        assertThat(llamar("DELETE", "/api/reservas/" + mia, yo, null).status()).isEqualTo(204);
        assertThat(get("/api/reservas/" + reservaAjena, otro).status()).isEqualTo(200);
    }

    @Test
    void elPersonalDeOtraEmpresaNoTocaLaReserva() throws Exception {
        Cuenta cliente = cuenta(b.empresa());
        Cuenta operario = personal(a, OPERARIO_CAJA);
        long id = crear("/api/reservas", cliente, reserva(b, cliente.id(), vehiculo(cliente.personaId())));

        assertThat(llamar("DELETE", "/api/reservas/" + id, operario, null).status()).isEqualTo(403);
    }
}
