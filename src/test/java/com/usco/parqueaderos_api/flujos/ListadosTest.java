package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.common.dto.Pagina;
import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

class ListadosTest extends ApiTestBase {

    @Test
    void sinPaginaLlegaTodoYConPaginaUnTrozoConElTotal() throws Exception {
        Cuenta admin = cuenta(a.empresa(), ADMIN);
        long primero = ticket(a, vehiculo(null));
        salida(primero);
        long segundo = ticket(a, vehiculo(null));
        long ajeno = ticket(b, vehiculo(null));

        assertThat(get("/api/tickets", admin).ids()).containsExactly(primero, segundo).doesNotContain(ajeno);
        assertThat(get("/api/tickets?page=0&size=1", admin).ids()).containsExactly(primero);
        assertThat(get("/api/tickets?page=1&size=1", admin).ids()).containsExactly(segundo);
        assertThat(get("/api/tickets?size=1&recientes=true", admin).ids()).containsExactly(segundo);
        assertThat(get("/api/tickets?page=5", admin).ids()).isEmpty();
        assertThat(cabeceraTotal("/api/tickets?size=1", admin)).isEqualTo("2");
        assertThat(cabeceraTotal("/api/tickets", admin)).isEqualTo("2");
    }

    @Test
    void losFiltrosNoAbrenLoDeOtraEmpresa() throws Exception {
        Cuenta admin = cuenta(a.empresa(), ADMIN);
        long cerrado = ticketDeHaceDosHoras(vehiculo(null));
        salida(cerrado);
        long abierto = ticket(a, vehiculo(null));
        ticket(b, vehiculo(null));

        assertThat(get("/api/tickets?estado=EN_CURSO", admin).ids()).containsExactly(abierto);
        assertThat(get("/api/tickets?parqueaderoId=" + a.parqueadero(), admin).ids()).containsExactly(cerrado, abierto);
        assertThat(get("/api/tickets?parqueaderoId=" + b.parqueadero(), admin).ids()).isEmpty();
        assertThat(get("/api/facturas?estado=PENDIENTE&size=10", admin).data()).hasSize(1);
        assertThat(get("/api/pagos?size=10&parqueaderoId=" + a.parqueadero(), admin).data()).isEmpty();
        assertThat(get("/api/reservas?size=10&estado=PENDIENTE", admin).data()).isEmpty();
        assertThat(get("/api/vehiculos?soloMiEmpresa=true&size=1", admin).data()).hasSize(1);
        assertThat(get("/api/personas?size=1&recientes=true", root).data()).hasSize(1);
    }

    private String cabeceraTotal(String ruta, Cuenta quien) throws Exception {
        MockHttpServletResponse respuesta = mvc.perform(
                request(HttpMethod.GET, ruta).header("Authorization", "Bearer " + quien.token())).andReturn().getResponse();
        return respuesta.getHeader(Pagina.TOTAL);
    }
}
