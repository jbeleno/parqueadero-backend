package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Set;

/** Una foto subida, ya comprobada y achicada a 1280x720 como mucho. */
record ImagenDeCamara(byte[] bytes, String contentType) {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int MAX_ANCHO = 1280;
    private static final int MAX_ALTO = 720;
    private static final Set<String> TIPOS = Set.of("image/jpeg", "image/jpg", "image/png");

    static ImagenDeCamara desde(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessException("Archivo vacio", "ERR_FILE_EMPTY");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new BusinessException("El archivo excede el maximo de 5MB", "ERR_FILE_TOO_LARGE");
        }
        BufferedImage imagen = leer(archivo);
        String tipo = tipo(archivo.getContentType(), archivo.getOriginalFilename());
        if (!TIPOS.contains(tipo)) {
            throw new BusinessException("Tipo de imagen no permitido. Acepta JPG/PNG.", "ERR_INVALID_MIME");
        }
        String formato = tipo.equals("image/png") ? "png" : "jpg";
        return new ImagenDeCamara(escribir(achicar(imagen), formato), "image/" + formato);
    }

    private static BufferedImage leer(MultipartFile archivo) {
        byte[] bytes;
        try {
            bytes = archivo.getBytes();
        } catch (IOException e) {
            throw new BusinessException("Fallo leyendo el archivo", "ERR_FILE_READ");
        }
        BufferedImage imagen;
        try {
            imagen = ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IOException e) {
            throw new BusinessException("Fallo decodificando la imagen", "ERR_INVALID_IMAGE");
        }
        if (imagen == null) {
            throw new BusinessException("El archivo no es una imagen valida (JPG/PNG)", "ERR_INVALID_IMAGE");
        }
        return imagen;
    }

    private static byte[] escribir(BufferedImage imagen, String formato) {
        try {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            ImageIO.write(imagen, formato, salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new BusinessException("Fallo encodeando la imagen", "ERR_IMAGE_ENCODE");
        }
    }

    private static BufferedImage achicar(BufferedImage original) {
        int ancho = original.getWidth();
        int alto = original.getHeight();
        if (ancho <= MAX_ANCHO && alto <= MAX_ALTO) return original;

        double escala = Math.min((double) MAX_ANCHO / ancho, (double) MAX_ALTO / alto);
        int nuevoAncho = (int) Math.round(ancho * escala);
        int nuevoAlto = (int) Math.round(alto * escala);
        BufferedImage achicada = new BufferedImage(nuevoAncho, nuevoAlto, original.getColorModel().hasAlpha()
                ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D lienzo = achicada.createGraphics();
        lienzo.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        lienzo.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        lienzo.drawImage(original, 0, 0, nuevoAncho, nuevoAlto, null);
        lienzo.dispose();
        return achicada;
    }

    /** La extensión manda sobre la cabecera, que algunos clientes mandan genérica. */
    private static String tipo(String cabecera, String nombre) {
        if (nombre != null) {
            String minusculas = nombre.toLowerCase();
            if (minusculas.endsWith(".png")) return "image/png";
            if (minusculas.endsWith(".jpg") || minusculas.endsWith(".jpeg")) return "image/jpeg";
        }
        return cabecera == null ? "image/jpeg" : cabecera.toLowerCase();
    }
}
