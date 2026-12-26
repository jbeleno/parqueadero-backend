package com.usco.parqueaderos_api;

import com.usco.parqueaderos_api.common.service.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Date;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Arranca la app completa contra un PostGIS real; sin DB_URL se omite. */
@SpringBootTest(properties = {
        "app.jwt.secret=c2VjcmV0by1kZS1wcnVlYmFzLXNvbG8tcGFyYS1sb3MtdGVzdHMtZGUtaW50ZWdyYWNpb24=",
        "spring.mail.username=tests@localhost",
        "app.images.dir=target/test-images",
        "app.ocr.enabled=false"
})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class ParqueaderosApiApplicationTests {

    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean EmailService emailService;

    @Test
    void registroConfirmacionLoginYPerfil() throws Exception {
        String id = UUID.randomUUID().toString().substring(0, 12);
        String correo = id + "@local.test";
        String registro = json.writeValueAsString(Map.of(
                "nombre", "Ana", "apellido", "Ruiz", "tipoDocumento", "CC",
                "numeroDocumento", id, "correo", correo, "password", "clave-de-prueba"));

        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(registro))
                .andExpect(status().isCreated());
        jdbc.update("UPDATE usuario SET confirmado = true WHERE correo = ?", correo);

        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", correo, "password", "clave-de-prueba"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).at("/data/accessToken").asString();

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correo").value(correo));
        mvc.perform(get("/api/admin/usuarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void healthEsPublicoYElRestoNo() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me")).andExpect(status().isForbidden());
    }

    @Test
    void errorDeValidacionConservaSuForma() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("ERR_VALIDATION"))
                .andExpect(jsonPath("$.errors.correo").exists())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void lasFechasSalenEnElFormatoDeSiempre() {
        assertThat(json.writeValueAsString(Date.valueOf("2026-01-02"))).isEqualTo("\"2026-01-02\"");
        assertThat(json.writeValueAsString(LocalDateTime.of(2026, 1, 2, 3, 4, 5)))
                .isEqualTo("\"2026-01-02T03:04:05\"");
    }
}
