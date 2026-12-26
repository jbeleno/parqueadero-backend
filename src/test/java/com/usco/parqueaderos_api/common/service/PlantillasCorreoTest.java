package com.usco.parqueaderos_api.common.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PlantillasCorreoTest {

    @Test
    void elNombreNoMeteHtmlEnElCorreo() {
        String nombre = "<a href=\"https://malo.test\">Ana</a>";

        assertThat(PlantillasCorreo.confirmacion(nombre, "123456")).doesNotContain("<a href").contains("&lt;a href");
        assertThat(PlantillasCorreo.recuperacion(nombre, "123456")).doesNotContain("<a href");
        assertThat(PlantillasCorreo.contrasenaCambiada(nombre, LocalDateTime.now())).doesNotContain("<a href");
    }

    @Test
    void elPinVaUnDigitoPorCaja() {
        String html = PlantillasCorreo.confirmacion("Ana Ruiz", "123456");

        assertThat(html).contains("Ana Ruiz").contains(">1</span>").contains(">6</span>").doesNotContain("%s");
    }
}
