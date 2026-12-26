package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Lo que la base impide aunque la aplicación se equivoque. */
class EsquemaTest extends ApiTestBase {

    @Test
    void dosReservasVigentesNoSeCruzanEnUnPunto() throws Exception {
        long vehiculo = vehiculo(null);
        reserva(vehiculo, "PENDIENTE", 0, 2);
        reserva(vehiculo, "CANCELADA", 1, 3);
        reserva(vehiculo, "CONFIRMADA", 2, 4);

        assertThatThrownBy(() -> reserva(vehiculo, "CONFIRMADA", 1, 3))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ex_reserva_punto_sin_solape");
        assertThatThrownBy(() -> reserva(vehiculo, "PENDIENTE", 9, 8))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_reserva_fin_posterior");
    }

    @Test
    void lasClavesAjenasEstanTodasValidadas() {
        assertThat(jdbc.queryForList("SELECT conname FROM pg_constraint WHERE contype = 'f' AND NOT convalidated", String.class))
                .isEmpty();
    }

    @Test
    void laVigenciaDeUnaTarifaNoTerminaAntesDeEmpezar() throws Exception {
        Respuesta alReves = llamar("POST", "/api/tarifas", root, Map.of("nombre", "Al revés", "valor", 1000, "unidad", "HORA",
                "parqueaderoId", a.parqueadero(), "tipoVehiculoId", 1,
                "fechaInicioVigencia", "2026-02-01", "fechaFinVigencia", "2026-01-01"));

        assertThat(List.of(alReves.status(), alReves.error())).containsExactly(422, "ERR_VIGENCIA_INVALIDA");
    }

    private void reserva(long vehiculo, String estado, int desde, int hasta) {
        jdbc.update("INSERT INTO reserva (fecha_hora_inicio, fecha_hora_fin, estado, parqueadero_id, punto_parqueo_id, "
                        + "usuario_id, vehiculo_id) "
                        + "VALUES (now()::timestamp + ? * interval '1 hour', now()::timestamp + ? * interval '1 hour', ?, ?, ?, ?, ?)",
                desde, hasta, estado, a.parqueadero(), a.punto(), root.id(), vehiculo);
    }
}
