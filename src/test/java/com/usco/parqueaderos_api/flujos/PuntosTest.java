package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.notification.dto.NotificacionDTO;
import com.usco.parqueaderos_api.notification.service.NotificationService;
import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatcher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

/** Cómo está cada punto: libre, ocupado, reservado o archivado. */
class PuntosTest extends ApiTestBase {

    @MockitoBean private NotificationService notificaciones;

    @Test
    void unPuntoReservadoConSuCarroDentroSeCuentaUnaVez() throws Exception {
        otroPunto();
        long vehiculo = vehiculo(null);
        reserva(vehiculo, a.punto(), -1);
        cupo(1, 0, 1);

        ticket(a, vehiculo);
        cupo(1, 1, 0);
    }

    @Test
    void elPuntoFijoDeUnaSuscripcionNoEstaLibre() throws Exception {
        long otro = otroPunto();
        suscribir(vehiculo(null), otro);
        cupo(1, 0, 1);

        long ticket = ticket(a, vehiculo(null));
        assertThat(llamar("PATCH", "/api/tickets/" + ticket + "/punto", root, Map.of("puntoParqueoId", otro)).error())
                .isEqualTo("ERR_PUNTO_RESERVADO_SUSCRIPCION");
    }

    @Test
    void enUnPuntoArchivadoNiSeEntraNiSeReserva() throws Exception {
        assertThat(llamar("PATCH", archivar(a.punto()), root, null).status()).isEqualTo(200);

        assertThat(entrar(a.punto()).error()).isEqualTo("ERR_INVALID_STATE");
        assertThat(pedirReserva(vehiculo(null), a.punto(), 24).error()).isEqualTo("ERR_INVALID_STATE");
    }

    @Test
    void unPuntoConUnCarroDentroNoSeArchiva() throws Exception {
        long ticket = ticketDeHaceDosHoras(vehiculo(null));
        String plano = "/api/parqueaderos/" + a.parqueadero() + "/configuracion";
        Map<String, Object> sinPisos = Map.of("parkingLot", Map.of("id", a.parqueadero(), "name", "A"), "floors", List.of());

        assertThat(llamar("PATCH", archivar(a.punto()), root, null).error()).isEqualTo("ERR_POINT_OCCUPIED");
        assertThat(llamar("PUT", plano, root, sinPisos).status()).isEqualTo(409);
        assertThat(llamar("DELETE", plano, root, null).status()).isEqualTo(409);
        assertThat(get("/api/puntos-parqueo/" + a.punto(), root).data().path("estadoNombre").asString()).isEqualTo("ACTIVO");

        assertThat(salida(ticket).status()).isEqualTo(200);
        assertThat(llamar("PUT", plano, root, sinPisos).status()).isEqualTo(200);
    }

    @Test
    void archivarLoQueContieneElPuntoTambienLoSacaDelPlano() throws Exception {
        Map<String, Map<String, Object>> contenedores = Map.of(
                "/api/sub-secciones/" + a.subSeccion(), Map.of("nombre", "SS", "seccionId", a.seccion()),
                "/api/secciones/" + a.seccion(), Map.of("nombre", "S", "parqueaderoId", a.parqueadero(), "nivelId", a.nivel()),
                "/api/niveles/" + a.nivel(), Map.of("nombre", "N", "parqueaderoId", a.parqueadero()));
        for (var contenedor : contenedores.entrySet()) {
            String ruta = contenedor.getKey();
            Map<String, Object> datos = new HashMap<>(contenedor.getValue());
            long ticket = ticketDeHaceDosHoras(vehiculo(null));
            datos.put("estadoId", 3);
            assertThat(llamar("PATCH", ruta + "/archivar", root, null).error()).as(ruta).isEqualTo("ERR_POINT_OCCUPIED");
            assertThat(llamar("PUT", ruta, root, datos).error()).as(ruta).isEqualTo("ERR_POINT_OCCUPIED");

            salida(ticket);
            assertThat(llamar("PATCH", ruta + "/archivar", root, null).status()).as(ruta).isEqualTo(200);
            assertThat(total()).as(ruta).isZero();
            assertThat(entrar(a.punto()).error()).as(ruta).isEqualTo("ERR_INVALID_STATE");

            datos.put("estadoId", 1);
            assertThat(llamar("PUT", ruta, root, datos).status()).as(ruta).isEqualTo(200);
            assertThat(total()).as(ruta).isEqualTo(1);
        }
    }

    @Test
    void unPuntoConUnCarroDentroNoSeArchivaAunqueALaVezCambieDeParqueadero() throws Exception {
        ticket(a, vehiculo(null));
        assertThat(llamar("PUT", "/api/puntos-parqueo/" + a.punto(), root, Map.of("nombre", "P", "subSeccionId", b.subSeccion(),
                "tipoPuntoParqueoId", 1, "estadoId", 3)).error()).isEqualTo("ERR_POINT_OCCUPIED");
    }

    @Test
    void elAvisoDiceComoQuedaElPuntoDeVerdad() throws Exception {
        long vehiculo = vehiculo(null);
        long futura = reserva(vehiculo, a.punto(), 48);
        avisado("free");

        ticket(a, vehiculo);
        avisado("occupied");
        assertThat(llamar("DELETE", "/api/reservas/" + futura, root, null).status()).isIn(200, 204);
        verify(notificaciones, timeout(5000).times(2)).notificarParqueadero(eq(a.parqueadero()), argThat(es("occupied")));
        verify(notificaciones, never()).notificarParqueadero(any(), argThat(es("reserved")));
    }

    private void avisado(String estado) {
        verify(notificaciones, timeout(5000)).notificarParqueadero(eq(a.parqueadero()), argThat(es(estado)));
    }

    private static ArgumentMatcher<NotificacionDTO> es(String estado) {
        return aviso -> "SPOT_STATUS_CHANGE".equals(aviso.getTipo())
                && aviso.getData() instanceof Map<?, ?> datos && estado.equals(datos.get("estado"));
    }

    private void cupo(int libres, int ocupados, int reservados) throws Exception {
        JsonNode cupo = get("/api/parqueaderos/" + a.parqueadero() + "/disponibilidad", root).data();
        assertThat(List.of(cupo.path("total").asInt(), cupo.path("disponibles").asInt(), cupo.path("ocupados").asInt(),
                cupo.path("reservados").asInt())).containsExactly(2, libres, ocupados, reservados);
    }

    private int total() throws Exception {
        return get("/api/parqueaderos/" + a.parqueadero() + "/disponibilidad", root).data().path("total").asInt();
    }

    private Respuesta entrar(long punto) throws Exception {
        return llamar("POST", "/api/tickets", root, Map.of("vehiculoId", vehiculo(null), "puntoParqueoId", punto,
                "tarifaId", a.tarifa(), "parqueaderoId", a.parqueadero()));
    }

    private long otroPunto() throws Exception {
        return crear("/api/puntos-parqueo", root, Map.of("nombre", "P " + unico(), "subSeccionId", a.subSeccion(),
                "tipoPuntoParqueoId", 1, "estadoId", 1));
    }

    private void suscribir(long vehiculo, long punto) throws Exception {
        jdbc.update("UPDATE tarifa SET precio_mensualidad = 90000 WHERE id = ?", a.tarifa());
        crear("/api/suscripciones", root, Map.of("vehiculoId", vehiculo, "parqueaderoId", a.parqueadero(), "tarifaId", a.tarifa(),
                "tipo", "MENSUAL", "montoPagado", 90_000, "puntoParqueoReservadoId", punto));
    }

    private long reserva(long vehiculo, long punto, int enHoras) throws Exception {
        Respuesta reserva = pedirReserva(vehiculo, punto, enHoras);
        assertThat(reserva.status()).as("%s", reserva.body()).isEqualTo(201);
        return reserva.data().path("id").asLong();
    }

    private Respuesta pedirReserva(long vehiculo, long punto, int enHoras) throws Exception {
        LocalDateTime inicio = LocalDateTime.now().plusHours(enHoras);
        return llamar("POST", "/api/reservas", root, Map.of("fechaHoraInicio", inicio.toString(),
                "fechaHoraFin", inicio.plusHours(3).toString(), "usuarioId", root.id(), "parqueaderoId", a.parqueadero(),
                "vehiculoId", vehiculo, "puntoParqueoId", punto, "estado", "CONFIRMADA"));
    }

    private static String archivar(long punto) {
        return "/api/puntos-parqueo/" + punto + "/archivar";
    }
}
