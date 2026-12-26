package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.parking.entity.TipoCamara;
import com.usco.parqueaderos_api.soporte.ApiTestBase;
import com.usco.parqueaderos_api.ticket.service.PlacaDetectadaService;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara.Accion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Lo que pasa cuando una cámara lee una placa. */
class CamarasTest extends ApiTestBase {

    @Autowired private PlacaDetectadaService placas;

    private final String placa = unico();
    @Test
    void laCamaraDeEntradaAbreElTicketYLaDeSalidaLoCobra() {
        ResultadoCamara entrada = lee(TipoCamara.ENTRADA);
        assertThat(entrada.accion()).as(entrada.mensaje()).isEqualTo(Accion.ENTRADA_REGISTRADA);
        assertThat(entrada.vehiculoCreado()).isTrue();
        assertThat(entrada.puntoParqueoId()).isEqualTo(a.punto());
        jdbc.update("UPDATE ticket SET fecha_hora_entrada = fecha_hora_entrada - interval '2 hours' WHERE id = ?", entrada.ticketId());

        ResultadoCamara salida = lee(TipoCamara.SALIDA);
        assertThat(salida.accion()).as(salida.mensaje()).isEqualTo(Accion.SALIDA_REGISTRADA);
        assertThat(salida.montoCalculado()).isPositive();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM factura WHERE ticket_id = ?", Long.class, entrada.ticketId())).isEqualTo(1);
    }

    @Test
    void leerDosVecesLaMismaPlacaNoAbreDosTickets() throws Exception {
        List<Integer> acciones = aLaVez(() -> lee(TipoCamara.ENTRADA).accion().ordinal());

        assertThat(acciones).containsExactly(Accion.ENTRADA_REGISTRADA.ordinal(), Accion.ENTRADA_DUPLICADA.ordinal());
        assertThat(lee(TipoCamara.ENTRADA).accion()).isEqualTo(Accion.ENTRADA_DUPLICADA);
    }

    @Test
    void laPlacaEsLaMismaConGuionesYEnMinusculas() throws Exception {
        String conGuion = placa.substring(0, 3).toLowerCase() + "-" + placa.substring(3);
        long registrado = crear("/api/vehiculos", root, Map.of("placa", conGuion, "tipoVehiculoId", 1));
        assertThat(get("/api/vehiculos/" + registrado, root).data().path("placa").asString()).isEqualTo(placa);
        assertThat(llamar("POST", "/api/vehiculos", root, Map.of("placa", placa, "tipoVehiculoId", 1)).status()).isEqualTo(409);

        jdbc.update("UPDATE vehiculo SET placa = ? WHERE id = ?", conGuion, registrado);
        assertThat(lee(TipoCamara.ENTRADA).vehiculoId()).as("guardada con guion").isEqualTo(registrado);
        assertThat(lee(TipoCamara.SALIDA).accion()).isEqualTo(Accion.SALIDA_REGISTRADA);
    }

    @Test
    void siYaPagoEnLaCajaLaCamaraSoloConfirmaQueSalio() throws Exception {
        long ticket = lee(TipoCamara.ENTRADA).ticketId();
        assertThat(salida(ticket).status()).isEqualTo(200);

        assertThat(lee(TipoCamara.SALIDA).accion()).isEqualTo(Accion.SALIDA_CONFIRMADA_FISICA);
        assertThat(get("/api/tickets/" + ticket, root).data().path("fechaHoraSalidaFisica").isNull()).isFalse();

        jdbc.update("UPDATE ticket SET fecha_hora_salida = fecha_hora_salida - interval '30 minutes' WHERE id = ?", ticket);
        assertThat(lee(TipoCamara.SALIDA).accion()).as("cobrado hace rato").isEqualTo(Accion.SALIDA_SIN_TICKET);
    }

    @Test
    void laCamaraNoDaUnPuntoReservadoNiUnoEspecial() throws Exception {
        long vehiculoConReserva = vehiculo(root.personaId());
        LocalDateTime ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        jdbc.update("INSERT INTO reserva (usuario_id, vehiculo_id, parqueadero_id, punto_parqueo_id, estado, "
                        + "fecha_hora_inicio, fecha_hora_fin) VALUES (?, ?, ?, ?, 'CONFIRMADA', ?, ?)",
                root.id(), vehiculoConReserva, a.parqueadero(), a.punto(), ahora.minusHours(1), ahora.plusHours(1));
        puntoAdministrativo();

        ResultadoCamara sinSitio = lee(TipoCamara.ENTRADA);
        assertThat(sinSitio.accion()).isEqualTo(Accion.ERROR);
        assertThat(sinSitio.mensaje()).contains("No hay puntos");

        String placaReserva = jdbc.queryForObject("SELECT placa FROM vehiculo WHERE id = ?", String.class, vehiculoConReserva);
        assertThat(placas.procesar(a.parqueadero(), TipoCamara.ENTRADA, placaReserva).puntoParqueoId()).isEqualTo(a.punto());
    }

    @Test
    void loQueNoSePuedeHacerSeDiceSinRomper() {
        assertThat(lee(TipoCamara.SEGURIDAD).accion()).isEqualTo(Accion.SOLO_DETECCION);
        assertThat(lee(TipoCamara.SALIDA).accion()).isEqualTo(Accion.SALIDA_SIN_TICKET);
        assertThat(placas.procesar(Long.MAX_VALUE, TipoCamara.ENTRADA, placa).accion()).isEqualTo(Accion.ERROR);
        jdbc.update("UPDATE tarifa SET activo = false WHERE id = ?", a.tarifa());
        assertThat(lee(TipoCamara.ENTRADA).mensaje()).contains("No hay tarifa");
    }

    private ResultadoCamara lee(TipoCamara tipo) {
        return placas.procesar(a.parqueadero(), tipo, placa);
    }

    private void puntoAdministrativo() throws Exception {
        jdbc.update("UPDATE punto_parqueo SET tipo_punto_parqueo_id = "
                + "(SELECT id FROM tipo_punto_parqueo WHERE nombre = 'administrativo') WHERE id = ?", punto(a.subSeccion()));
    }
}
