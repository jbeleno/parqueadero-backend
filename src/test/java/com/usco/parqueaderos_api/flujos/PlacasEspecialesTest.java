package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.parking.entity.TipoCamara;
import com.usco.parqueaderos_api.soporte.ApiTestBase;
import com.usco.parqueaderos_api.ticket.service.PlacaDetectadaService;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara.Accion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PlacasEspecialesTest extends ApiTestBase {

    private static final String MOTIVO = "se fue tres veces sin pagar";

    @Autowired private PlacaDetectadaService camaras;

    private final String placa = unico();

    @Test
    void unaPlacaVetadaNoEntraNiPorLaCajaNiPorLaCamara() throws Exception {
        listar(a, "VETADA", placa.substring(0, 3).toLowerCase() + "-" + placa.substring(3));

        Respuesta caja = entrar(a);
        assertThat(caja.error()).isEqualTo("ERR_PLACA_VETADA");
        assertThat(caja.body().path("message").asString()).contains(MOTIVO);

        ResultadoCamara camara = camaras.procesar(a.parqueadero(), TipoCamara.ENTRADA, placa);
        assertThat(camara.accion()).isEqualTo(Accion.ERROR);
        assertThat(camara.mensaje()).contains(MOTIVO);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM vehiculo WHERE placa = ?", Long.class, placa)).isZero();

        assertThat(entrar(b).status()).as("en el otro parqueadero").isEqualTo(201);
    }

    @Test
    void alQuitarlaOAlVencerVuelveAEntrar() throws Exception {
        long id = listar(a, "VETADA", placa);
        jdbc.update("UPDATE placa_especial SET vigente_hasta = current_date - 1 WHERE id = ?", id);
        long nueva = listar(a, "VETADA", placa);
        assertThat(entrar(a).error()).isEqualTo("ERR_PLACA_VETADA");

        assertThat(llamar("DELETE", ruta(a) + "/" + nueva, root, null).status()).isEqualTo(200);

        assertThat(get(ruta(a), root).ids()).isEmpty();
        assertThat(entrar(a).status()).isEqualTo(201);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE tabla = 'placa_especial' AND empresa_id = ?",
                Long.class, a.empresa())).isEqualTo(3);
    }

    @Test
    void aUnaPlacaExentaNoSeLeCobraNiSeLeFactura() throws Exception {
        long ticket = entrar(a).data().path("id").asLong();
        jdbc.update("UPDATE ticket SET fecha_hora_entrada = fecha_hora_entrada - interval '2 hours' WHERE id = ?", ticket);
        listar(a, "EXENTA", placa);

        assertThat(salida(ticket).data().path("montoCalculado").asDouble()).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM factura WHERE ticket_id = ?", Long.class, ticket)).isZero();
    }

    @Test
    void laListaLaVeElPersonalYSoloLaCambiaQuienAdministra() throws Exception {
        long id = listar(a, "VETADA", placa);
        Map<String, Object> otra = Map.of("placa", unico(), "tipo", "EXENTA", "motivo", "vehiculo de la empresa");

        Cuenta cajero = personal(a, OPERARIO_CAJA);
        assertThat(get(ruta(a), cajero).ids()).containsExactly(id);
        assertThat(llamar("POST", ruta(a), cajero, otra).status()).isEqualTo(403);
        assertThat(llamar("DELETE", ruta(a) + "/" + id, cajero, null).status()).isEqualTo(403);
        assertThat(llamar("POST", ruta(a), personal(a, ADMIN_PARQUEADERO), otra).status()).isEqualTo(201);

        for (Cuenta ajena : new Cuenta[]{cuenta(b.empresa(), ADMIN), personal(b, ADMIN_PARQUEADERO), cuenta(a.empresa(), USER)}) {
            assertThat(get(ruta(a), ajena).status()).isEqualTo(403);
            assertThat(llamar("POST", ruta(a), ajena, otra).status()).isEqualTo(403);
            assertThat(llamar("DELETE", ruta(a) + "/" + id, ajena, null).status()).isEqualTo(403);
        }
        assertThat(llamar("DELETE", ruta(b) + "/" + id, root, null).status()).as("de otro parqueadero").isEqualTo(404);
    }

    @Test
    void unaPlacaEstaUnaSolaVezYConMotivo() throws Exception {
        listar(a, "VETADA", placa);

        assertThat(llamar("POST", ruta(a), root, Map.of("placa", placa, "tipo", "EXENTA", "motivo", MOTIVO)).error())
                .isEqualTo("ERR_PLACA_YA_EN_LISTA");
        assertThat(llamar("POST", ruta(a), root, Map.of("placa", unico(), "tipo", "EXENTA", "motivo", "corto")).status()).isEqualTo(400);
        assertThat(llamar("POST", ruta(a), root, Map.of("placa", unico(), "tipo", "OTRO", "motivo", MOTIVO)).status()).isEqualTo(400);
        assertThat(llamar("POST", ruta(a), root, Map.of("placa", " - ", "tipo", "VETADA", "motivo", MOTIVO)).status()).isEqualTo(400);
    }

    private long listar(Sede sede, String tipo, String placa) throws Exception {
        return crear(ruta(sede), root, Map.of("placa", placa, "tipo", tipo, "motivo", MOTIVO));
    }

    private Respuesta entrar(Sede sede) throws Exception {
        return llamar("POST", "/api/tickets/manual", root, Map.of("parqueaderoId", sede.parqueadero(),
                "puntoParqueoId", sede.punto(), "tarifaId", sede.tarifa(), "tipoVehiculoId", 1, "placa", placa));
    }

    private static String ruta(Sede sede) {
        return "/api/parqueaderos/" + sede.parqueadero() + "/placas-especiales";
    }
}
