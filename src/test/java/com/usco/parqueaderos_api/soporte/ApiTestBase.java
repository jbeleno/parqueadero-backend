package com.usco.parqueaderos_api.soporte;

import com.usco.parqueaderos_api.common.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Dos empresas con su parqueadero y usuarios de cada rol, contra un PostGIS real. */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.jwt.secret=c2VjcmV0by1kZS1wcnVlYmFzLXNvbG8tcGFyYS1sb3MtdGVzdHMtZGUtaW50ZWdyYWNpb24=",
        "spring.mail.username=tests@localhost",
        "app.images.dir=target/test-images",
        "app.ocr.enabled=false",
        "app.security.intentos-por-minuto-ip=100000"
})
@AutoConfigureMockMvc
@ApiTestBase.ConPostgis
public abstract class ApiTestBase {

    // @Inherited: la condición de JUnit no pasa sola a las subclases
    @Inherited
    @Retention(RetentionPolicy.RUNTIME)
    @EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
    @interface ConPostgis {}

    protected static final long USER = 1, ADMIN = 2, SUPER_ADMIN = 3, ADMIN_PARQUEADERO = 4, OPERARIO_CAJA = 5;
    protected static final String CLAVE = "clave-de-prueba";

    @Autowired protected MockMvc mvc;
    @Autowired protected JsonMapper json;
    @Autowired protected JdbcTemplate jdbc;
    @MockitoBean protected EmailService emailService;

    public record Cuenta(long id, long personaId, String correo, String token) {}

    public record Sede(long empresa, long parqueadero, long nivel, long seccion, long subSeccion, long punto, long tarifa) {}

    public record Respuesta(int status, JsonNode body) {
        public JsonNode data() { return body.path("data"); }
        public String error() { return body.path("errorCode").asString(); }
        public List<Long> ids() {
            List<Long> ids = new ArrayList<>();
            data().forEach(n -> ids.add(n.path("id").asLong()));
            return ids;
        }
    }

    protected Cuenta root;
    protected Sede a, b;

    @BeforeEach
    void dosEmpresas() throws Exception {
        root = cuenta(1, SUPER_ADMIN);
        a = sede("A");
        b = sede("B");
    }

    protected static String unico() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    protected Respuesta llamar(String metodo, String ruta, Cuenta quien, Object cuerpo) throws Exception {
        var req = request(HttpMethod.valueOf(metodo), ruta)
                .header("X-Motivo-Operacion", "prueba automatizada de permisos");
        if (quien != null) req.header("Authorization", "Bearer " + quien.token());
        if (cuerpo != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        var res = mvc.perform(req).andReturn().getResponse();
        String texto = res.getContentAsString();
        boolean esJson = texto.startsWith("{") || texto.startsWith("[");
        return new Respuesta(res.getStatus(), json.readTree(esJson ? texto : "{}"));
    }

    protected Respuesta get(String ruta, Cuenta quien) throws Exception {
        return llamar("GET", ruta, quien, null);
    }

    protected long crear(String ruta, Cuenta quien, Object cuerpo) throws Exception {
        Respuesta r = llamar("POST", ruta, quien, cuerpo);
        assertThat(r.status()).as("POST %s -> %s", ruta, r.body()).isIn(200, 201);
        return r.data().path("id").asLong();
    }

    protected Cuenta cuenta(long empresa, long... roles) throws Exception {
        return cuentaDe(empresa, List.of(), roles);
    }

    /** Personal de una sede: con su rol y asignado al parqueadero. */
    protected Cuenta personal(Sede sede, long rol) throws Exception {
        return cuentaDe(sede.empresa(), List.of(new long[]{sede.parqueadero(), rol}), rol);
    }

    /** abrir caja rechaza a quien conserve el rol USER que da el registro. */
    protected Cuenta sinRolUsuario(Cuenta cuenta) {
        jdbc.update("DELETE FROM usuario_rol WHERE usuario_id = ? AND rol_id = ?", cuenta.id(), USER);
        return cuenta;
    }

    private Cuenta cuentaDe(long empresa, List<long[]> asignaciones, long... roles) throws Exception {
        String id = unico();
        String correo = id.toLowerCase() + "@local.test";
        assertThat(llamar("POST", "/api/auth/registro", null, Map.of(
                "nombre", "Prueba", "apellido", id, "tipoDocumento", "CC", "numeroDocumento", id,
                "correo", correo, "password", CLAVE, "empresaId", empresa)).status()).isEqualTo(201);
        jdbc.update("UPDATE usuario SET confirmado = true WHERE correo = ?", correo);
        Long usuarioId = jdbc.queryForObject("SELECT id FROM usuario WHERE correo = ?", Long.class, correo);
        Long personaId = jdbc.queryForObject("SELECT persona_id FROM usuario WHERE id = ?", Long.class, usuarioId);
        for (long rol : roles) {
            jdbc.update("INSERT INTO usuario_rol (usuario_id, rol_id) SELECT ?, ? WHERE NOT EXISTS "
                    + "(SELECT 1 FROM usuario_rol WHERE usuario_id = ? AND rol_id = ?)", usuarioId, rol, usuarioId, rol);
        }
        for (long[] asignacion : asignaciones) {
            jdbc.update("INSERT INTO usuario_parqueadero (usuario_id, parqueadero_id, rol_id, asignado_en, activo) "
                    + "VALUES (?, ?, ?, now(), true)", usuarioId, asignacion[0], asignacion[1]);
        }
        Respuesta login = llamar("POST", "/api/auth/login", null, Map.of("correo", correo, "password", CLAVE));
        return new Cuenta(usuarioId, personaId, correo, login.data().path("accessToken").asString());
    }

    private Sede sede(String letra) throws Exception {
        String n = letra + "-" + unico();
        long empresa = crear("/api/empresas", root, Map.of("nombre", "Empresa " + n, "estadoId", 1));
        long parqueadero = crear("/api/parqueaderos", root, parqueaderoNuevo(empresa, "Parqueadero " + n));
        long nivel = crear("/api/niveles", root, Map.of("nombre", "N " + n, "parqueaderoId", parqueadero, "estadoId", 1));
        long seccion = crear("/api/secciones", root, Map.of(
                "nombre", "S " + n, "parqueaderoId", parqueadero, "nivelId", nivel, "estadoId", 1));
        long subSeccion = crear("/api/sub-secciones", root, Map.of("nombre", "SS " + n, "seccionId", seccion, "estadoId", 1));
        long punto = punto(subSeccion);
        long tarifa = crear("/api/tarifas", root, Map.of(
                "nombre", "T " + n, "valor", 1000, "unidad", "HORA", "parqueaderoId", parqueadero, "tipoVehiculoId", 1));
        return new Sede(empresa, parqueadero, nivel, seccion, subSeccion, punto, tarifa);
    }

    protected Map<String, Object> parqueaderoNuevo(long empresa, String nombre) {
        return new HashMap<>(Map.of("nombre", nombre, "ciudadId", 1, "empresaId", empresa,
                "tipoParqueaderoId", 1, "estadoId", 1));
    }

    protected long punto(long subSeccion) throws Exception {
        return crear("/api/puntos-parqueo", root, Map.of(
                "nombre", "P " + unico(), "subSeccionId", subSeccion, "tipoPuntoParqueoId", 1, "estadoId", 1));
    }

    protected long vehiculo(Long personaId) throws Exception {
        Map<String, Object> dto = new HashMap<>(Map.of("placa", unico(), "tipoVehiculoId", 1));
        if (personaId != null) dto.put("personaId", personaId);
        return crear("/api/vehiculos", root, dto);
    }

    protected long ticket(Sede sede, long vehiculo) throws Exception {
        return crear("/api/tickets", root, Map.of("vehiculoId", vehiculo, "puntoParqueoId", sede.punto(),
                "tarifaId", sede.tarifa(), "parqueaderoId", sede.parqueadero()));
    }

    protected long ticketDeHaceDosHoras(long vehiculo) throws Exception {
        long ticket = ticket(a, vehiculo);
        jdbc.update("UPDATE ticket SET fecha_hora_entrada = fecha_hora_entrada - interval '2 hours' WHERE id = ?", ticket);
        return ticket;
    }

    protected Respuesta salida(long ticket) throws Exception {
        return llamar("PATCH", "/api/tickets/" + ticket + "/salida", root, null);
    }

    /** Lanza la misma acción en dos hilos a la vez y devuelve los dos estados, ordenados. */
    protected static List<Integer> aLaVez(Callable<Integer> accion) throws Exception {
        try (ExecutorService hilos = Executors.newFixedThreadPool(2)) {
            CyclicBarrier salida = new CyclicBarrier(2);
            Callable<Integer> juntos = () -> {
                salida.await(10, TimeUnit.SECONDS);
                return accion.call();
            };
            Future<Integer> uno = hilos.submit(juntos), otro = hilos.submit(juntos);
            return Stream.of(uno.get(30, TimeUnit.SECONDS), otro.get(30, TimeUnit.SECONDS)).sorted().toList();
        }
    }
}
