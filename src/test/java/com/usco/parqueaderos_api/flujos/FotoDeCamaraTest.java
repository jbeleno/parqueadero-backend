package com.usco.parqueaderos_api.flujos;

import com.usco.parqueaderos_api.soporte.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.CRC32;

import static org.assertj.core.api.Assertions.assertThat;

class FotoDeCamaraTest extends ApiTestBase {

    private long camara;

    @BeforeEach
    void unaCamara() {
        camara = jdbc.queryForObject("INSERT INTO camara (nivel_id, nombre, estado_id) VALUES (?, 'Entrada', 1) RETURNING id",
                Long.class, a.nivel());
    }

    @Test
    void seGuardaReducidaYLaVeSoloSuEmpresa() throws Exception {
        assertThat(foto(root).getStatus()).as("sin foto todavía").isEqualTo(404);
        assertThat(subir(root, "f.jpg", imagen("jpg", 3000, 1000)).getStatus()).isEqualTo(200);

        MockHttpServletResponse foto = foto(cuenta(a.empresa(), ADMIN));
        assertThat(foto.getContentType()).isEqualTo("image/jpeg");
        assertThat(ancho(foto)).isEqualTo(1280);
        assertThat(foto(cuenta(b.empresa(), ADMIN)).getStatus()).isEqualTo(403);
        assertThat(subir(cuenta(b.empresa(), ADMIN), "f.jpg", imagen("jpg", 10, 10)).getStatus()).isEqualTo(403);
        assertThat(foto(cuenta(a.empresa())).getStatus()).as("un cliente, que se registra solo").isEqualTo(403);
        assertThat(foto(personal(a, OPERARIO_CAJA)).getStatus()).isEqualTo(200);
    }

    @Test
    void laNuevaSustituyeALaAnteriorAunqueCambieDeFormato() throws Exception {
        for (List<Object> paso : List.of(List.<Object>of("jpg", 100), List.<Object>of("png", 200), List.<Object>of("jpg", 300))) {
            String formato = (String) paso.get(0);
            int ancho = (int) paso.get(1);
            assertThat(subir(root, "f." + formato, imagen(formato, ancho, 50)).getStatus()).isEqualTo(200);
            assertThat(ancho(foto(root))).as(formato).isEqualTo(ancho);
        }
    }

    @Test
    void unPngTransparenteConNombreDeJpgTambienVale() throws Exception {
        assertThat(subir(root, "f.jpg", imagen("png", 40, 40)).getStatus()).isEqualTo(200);
        assertThat(ancho(foto(root))).isEqualTo(40);
    }

    @Test
    void loQueNoEsUnaFotoNoEntra() throws Exception {
        assertThat(error(subir(root, "f.jpg", "hola".getBytes(StandardCharsets.UTF_8)))).isEqualTo("ERR_INVALID_IMAGE");
        assertThat(error(subir(root, "f.gif", imagen("png", 10, 10)))).isEqualTo("ERR_INVALID_MIME");
        assertThat(error(subir(root, "f.jpg", new byte[0]))).isEqualTo("ERR_FILE_EMPTY");
        assertThat(error(subir(root, "f.png", cabeceraDePngDe(60_000, 60_000)))).isEqualTo("ERR_FILE_TOO_LARGE");
    }

    private MockHttpServletResponse subir(Cuenta quien, String nombre, byte[] bytes) throws Exception {
        String tipo = nombre.endsWith("gif") ? "image/gif" : MediaType.IMAGE_JPEG_VALUE;
        return mvc.perform(MockMvcRequestBuilders.multipart("/api/camaras/" + camara + "/imagen")
                .file(new MockMultipartFile("file", nombre, tipo, bytes))
                .header("Authorization", "Bearer " + quien.token())).andReturn().getResponse();
    }

    private MockHttpServletResponse foto(Cuenta quien) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/camaras/" + camara + "/imagen")
                .header("Authorization", "Bearer " + quien.token())).andReturn().getResponse();
    }

    private String error(MockHttpServletResponse respuesta) throws Exception {
        return json.readTree(respuesta.getContentAsString()).path("errorCode").asString();
    }

    private static int ancho(MockHttpServletResponse respuesta) throws Exception {
        return ImageIO.read(new ByteArrayInputStream(respuesta.getContentAsByteArray())).getWidth();
    }

    private static byte[] imagen(String formato, int ancho, int alto) throws Exception {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(ancho, alto, formato.equals("png")
                ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB), formato, salida);
        return salida.toByteArray();
    }

    /** Un PNG que dice medir eso; los puntos no hacen falta para rechazarlo. */
    private static byte[] cabeceraDePngDe(int ancho, int alto) throws Exception {
        byte[] png = imagen("png", 1, 1);
        ByteBuffer.wrap(png).putInt(16, ancho).putInt(20, alto);
        CRC32 suma = new CRC32();
        suma.update(png, 12, 17);
        ByteBuffer.wrap(png).putInt(29, (int) suma.getValue());
        return png;
    }
}
