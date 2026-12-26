package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LinkPagoPermisosTest extends ApiTestBase {

    @Test
    void unaFacturaAjenaNoRevelaSuValorNiSuEstado() throws Exception {
        Cuenta yo = cuenta(a.empresa());
        long vehiculo = vehiculo(cuenta(b.empresa()).personaId());
        Long factura = jdbc.queryForObject("INSERT INTO factura (parqueadero_id, vehiculo_id, ticket_id, valor_total, "
                + "fecha_hora, estado) VALUES (?, ?, ?, 5000, now(), 'PENDIENTE') RETURNING id", Long.class,
                b.parqueadero(), vehiculo, ticket(b, vehiculo));

        for (double monto : new double[]{0, 999999, 10}) {
            assertThat(llamar("POST", "/api/pagos/link-pago", yo, Map.of("facturaId", factura, "monto", monto))
                    .status()).as("monto %s", monto).isEqualTo(403);
        }
    }
}
