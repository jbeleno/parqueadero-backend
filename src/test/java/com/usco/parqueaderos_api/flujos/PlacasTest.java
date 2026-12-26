package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.parking.entity.TipoCamara;
import com.usco.parqueaderos_api.soporte.ApiTestBase;
import com.usco.parqueaderos_api.ticket.service.PlacaDetectadaService;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara.Accion;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Dos fichas viejas de la misma placa, una con guion y otra sin él. */
class PlacasTest extends ApiTestBase {

    @Autowired private PlacaDetectadaService camaras;

    private final String junta = "Z" + unico(), conGuion = "Z-" + junta.substring(1);
    private long laDelGuion, laJunta;

    @BeforeEach
    void dosFichas() throws Exception {
        laDelGuion = vehiculo(null);
        laJunta = vehiculo(null);
        jdbc.update("UPDATE vehiculo SET placa = ? WHERE id = ?", conGuion, laDelGuion);
        jdbc.update("UPDATE vehiculo SET placa = ? WHERE id = ?", junta, laJunta);
    }

    @Test
    void entraLaFichaQueSeEscribio() throws Exception {
        assertThat(vehiculoDe(entrar(conGuion.toLowerCase()))).isEqualTo(laDelGuion);
        jdbc.update("UPDATE ticket SET estado = 'CERRADO', fecha_hora_salida = now() WHERE vehiculo_id = ?", laDelGuion);
        assertThat(vehiculoDe(entrar(junta))).isEqualTo(laJunta);
    }

    @Test
    void conElCarroDentroLaCajaYLaCamaraHablanDelMismoTicket() throws Exception {
        long ticket = entrar(conGuion).data().path("id").asLong();

        assertThat(entrar(junta).error()).isEqualTo("ERR_TICKET_DUPLICADO");
        assertThat(camaras.procesar(a.parqueadero(), TipoCamara.ENTRADA, junta).accion()).isEqualTo(Accion.ENTRADA_DUPLICADA);
        ResultadoCamara salida = camaras.procesar(a.parqueadero(), TipoCamara.SALIDA, junta);
        assertThat(salida.accion()).isEqualTo(Accion.SALIDA_REGISTRADA);
        assertThat(salida.ticketId()).isEqualTo(ticket);
    }

    @Test
    void quienPagaEnCajaSaleConSuTicketAunqueLaCamaraLeaLaOtraFicha() throws Exception {
        long ticket = entrar(conGuion).data().path("id").asLong();
        assertThat(salida(ticket).status()).isEqualTo(200);

        ResultadoCamara fisica = camaras.procesar(a.parqueadero(), TipoCamara.SALIDA, junta);
        assertThat(fisica.accion()).isEqualTo(Accion.SALIDA_CONFIRMADA_FISICA);
        assertThat(fisica.ticketId()).isEqualTo(ticket);
    }

    @Test
    void unTicketOlvidadoEnOtroParqueaderoNoDecideLaFicha() throws Exception {
        ticket(b, laDelGuion);

        ResultadoCamara entrada = camaras.procesar(a.parqueadero(), TipoCamara.ENTRADA, junta);
        assertThat(entrada.accion()).isEqualTo(Accion.ENTRADA_REGISTRADA);
        assertThat(entrada.vehiculoId()).isEqualTo(laJunta);
    }

    @Test
    void laDeLaMensualidadNoPagaAunqueLaCamaraLeaLaOtra() throws Exception {
        mensualidad(laDelGuion);

        ResultadoCamara entrada = camaras.procesar(a.parqueadero(), TipoCamara.ENTRADA, junta);
        assertThat(entrada.vehiculoId()).isEqualTo(laDelGuion);
        jdbc.update("UPDATE ticket SET fecha_hora_entrada = fecha_hora_entrada - interval '2 hours' WHERE id = ?", entrada.ticketId());
        assertThat(camaras.procesar(a.parqueadero(), TipoCamara.SALIDA, junta).montoCalculado()).isZero();
    }

    @Test
    void laMensualidadVaAntesQueElAbonoDeLaOtra() throws Exception {
        crear("/api/saldos/abonar", root, Map.of("vehiculoId", laJunta, "parqueaderoId", a.parqueadero(),
                "tarifaId", a.tarifa(), "monto", 50_000));
        assertThat(entraPorCamara()).isEqualTo(laJunta);
        jdbc.update("UPDATE ticket SET estado = 'ANULADO' WHERE vehiculo_id = ?", laJunta);

        mensualidad(laDelGuion);
        assertThat(entraPorCamara()).isEqualTo(laDelGuion);
    }

    @Test
    void laArchivadaNoGanaALaQueSeUsa() throws Exception {
        assertThat(llamar("PATCH", "/api/vehiculos/" + laJunta + "/archivar", root, null).status()).isEqualTo(200);

        assertThat(entraPorCamara()).isEqualTo(laDelGuion);
    }

    @Test
    void cadaUnaSeEditaSinChocarConLaOtra() throws Exception {
        entrar(conGuion);
        Respuesta editada = llamar("PUT", "/api/vehiculos/" + laDelGuion, root,
                Map.of("placa", conGuion, "tipoVehiculoId", 1, "color", "Rojo"));
        assertThat(editada.status()).isEqualTo(200);
        assertThat(editada.data().path("placa").asString()).isEqualTo(conGuion);

        assertThat(llamar("PUT", "/api/vehiculos/" + vehiculo(null), root,
                Map.of("placa", junta, "tipoVehiculoId", 1)).status()).isEqualTo(409);
    }

    private long entraPorCamara() {
        return camaras.procesar(a.parqueadero(), TipoCamara.ENTRADA, junta).vehiculoId();
    }

    private void mensualidad(long vehiculo) throws Exception {
        jdbc.update("UPDATE tarifa SET precio_mensualidad = 90000 WHERE id = ?", a.tarifa());
        crear("/api/suscripciones", root, Map.of("vehiculoId", vehiculo, "parqueaderoId", a.parqueadero(),
                "tarifaId", a.tarifa(), "tipo", "MENSUAL", "montoPagado", 90_000));
    }

    private Respuesta entrar(String placa) throws Exception {
        return llamar("POST", "/api/tickets/manual", root, Map.of("placa", placa, "tipoVehiculoId", 1, "tarifaId", a.tarifa(),
                "parqueaderoId", a.parqueadero(), "puntoParqueoId", punto(a.subSeccion())));
    }

    private static long vehiculoDe(Respuesta ticket) {
        assertThat(ticket.status()).as("%s", ticket.body()).isEqualTo(201);
        return ticket.data().path("vehiculoId").asLong();
    }
}
