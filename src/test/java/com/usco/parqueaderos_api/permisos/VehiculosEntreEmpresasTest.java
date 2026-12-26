package com.usco.parqueaderos_api.permisos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Vehículos y personas no son de ninguna empresa, pero quien trabaja en una no los usa para llegar a otra. */
class VehiculosEntreEmpresasTest extends ApiTestBase {

    private Cuenta adminA;
    private Cuenta clienteB;
    private long vehiculo;
    private long ticketEnB;

    @BeforeEach
    void unClienteDeB() throws Exception {
        adminA = cuenta(a.empresa(), ADMIN);
        clienteB = cuenta(b.empresa());
        vehiculo = vehiculo(clienteB.personaId());
        ticketEnB = ticket(b, vehiculo);
    }

    @Test
    void ponerseDeDuenoNoAbreLosDatosDeOtraEmpresa() throws Exception {
        Cuenta cajero = personal(a, OPERARIO_CAJA);
        salidaEnB();
        long factura = jdbc.queryForObject("SELECT id FROM factura WHERE ticket_id = ?", Long.class, ticketEnB);
        long pago = crear("/api/pagos", root, Map.of("facturaId", factura, "monto", 1, "metodo", "NEQUI"));

        for (Cuenta quien : new Cuenta[]{adminA, cajero}) {
            jdbc.update("UPDATE vehiculo SET persona_id = ? WHERE id = ?", quien.personaId(), vehiculo);
            for (String ruta : new String[]{"/api/tickets/" + ticketEnB, "/api/facturas/" + factura,
                    "/api/facturas/" + factura + "/recibo.txt", "/api/pagos/" + pago}) {
                assertThat(get(ruta, quien).status()).as(ruta).isEqualTo(403);
            }
        }
        jdbc.update("UPDATE vehiculo SET persona_id = ? WHERE id = ?", clienteB.personaId(), vehiculo);
        assertThat(get("/api/tickets/" + ticketEnB, clienteB).status()).isEqualTo(200);
        assertThat(get("/api/facturas/" + factura, clienteB).status()).isEqualTo(200);
    }

    @Test
    void unAdminNoCambiaElVehiculoQueSoloUsaOtraEmpresa() throws Exception {
        String ruta = "/api/vehiculos/" + vehiculo;
        Map<String, Object> cambio = Map.of("placa", unico(), "tipoVehiculoId", 1, "personaId", adminA.personaId());
        assertThat(llamar("PUT", ruta, adminA, cambio).status()).isEqualTo(403);
        assertThat(llamar("PATCH", ruta + "/archivar", adminA, null).status()).isEqualTo(403);
        assertThat(get(ruta, adminA).status()).as("verlo sí, para registrar a un visitante").isEqualTo(200);

        salidaEnB();
        ticket(a, vehiculo);
        assertThat(llamar("PUT", ruta, adminA, Map.of("placa", unico(), "tipoVehiculoId", 1)).status())
                .as("ya pasó por su empresa").isEqualTo(200);
        assertThat(llamar("PUT", "/api/vehiculos/" + vehiculo(null), adminA, cambio).status()).as("uno sin historial").isEqualTo(200);
    }

    @Test
    void unAdminNoCambiaLosDatosDeQuienTieneCuentaEnOtraEmpresa() throws Exception {
        Map<String, Object> datos = Map.of("nombre", "Otro", "apellido", "Nombre", "numeroDocumento", unico());
        assertThat(llamar("PUT", "/api/personas/" + clienteB.personaId(), adminA, datos).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/personas/" + root.personaId(), adminA, datos).status()).isEqualTo(403);
        assertThat(llamar("PUT", "/api/personas/" + cuenta(a.empresa()).personaId(), adminA, datos).status()).isEqualTo(200);
        assertThat(llamar("PUT", "/api/personas/" + clienteB.personaId(), clienteB, datos).status()).isEqualTo(200);
    }

    @Test
    void unAdminNoAbreCuentaParaElClienteDeMostradorDeOtraEmpresa() throws Exception {
        long persona = crear("/api/personas", root, Map.of("nombre", "Sin", "apellido", "Cuenta", "numeroDocumento", unico()));
        Map<String, Object> cuenta = Map.of("correo", unico().toLowerCase() + "@local.test", "password", CLAVE,
                "personaId", persona, "estadoId", 1);
        ticket(a, vehiculo(persona));
        jdbc.update("UPDATE ticket SET parqueadero_id = ? WHERE vehiculo_id IN (SELECT id FROM vehiculo WHERE persona_id = ?)",
                b.parqueadero(), persona);
        assertThat(llamar("POST", "/api/usuarios", adminA, cuenta).status()).isEqualTo(403);

        jdbc.update("UPDATE ticket SET parqueadero_id = ? WHERE vehiculo_id IN (SELECT id FROM vehiculo WHERE persona_id = ?)",
                a.parqueadero(), persona);
        assertThat(llamar("POST", "/api/usuarios", adminA, cuenta).status()).isEqualTo(201);
        jdbc.update("UPDATE usuario SET empresa_id = NULL WHERE persona_id = ?", clienteB.personaId());
        assertThat(llamar("POST", "/api/usuarios", adminA, Map.of("correo", unico().toLowerCase() + "@local.test",
                "password", CLAVE, "personaId", clienteB.personaId(), "estadoId", 1)).status()).isEqualTo(403);
    }

    private void salidaEnB() throws Exception {
        jdbc.update("UPDATE ticket SET fecha_hora_entrada = fecha_hora_entrada - interval '2 hours' WHERE id = ?", ticketEnB);
        assertThat(salida(ticketEnB).status()).isEqualTo(200);
    }
}
