package com.usco.parqueaderos_api.parking.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

/** Una foto subida, ya comprobada y achicada a 1280x720 como mucho. */
record ImagenDeCamara(byte[] bytes, String contentType) {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_PIXELES = 50_000_000;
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
        boolean esPng = tipo.equals("image/png");
        String formato = esPng ? "png" : "jpg";
        return new ImagenDeCamara(escribir(ajustar(imagen, formato), formato), esPng ? "image/png" : "image/jpeg");
    }

    /** Mira el tamaño antes de abrirla: un archivo pequeño puede ocupar gigas una vez descomprimido. */
    private static BufferedImage leer(MultipartFile archivo) {
        try (ImageInputStream entrada = ImageIO.createImageInputStream(archivo.getInputStream())) {
            Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) {
                throw new BusinessException("El archivo no es una imagen valida (JPG/PNG)", "ERR_INVALID_IMAGE");
            }
            ImageReader lector = lectores.next();
            try {
                lector.setInput(entrada, true, true);
                if ((long) lector.getWidth(0) * lector.getHeight(0) > MAX_PIXELES) {
                    throw new BusinessException("La imagen no puede pasar de 50 megapíxeles", "ERR_FILE_TOO_LARGE");
                }
                return lector.read(0);
            } finally {
                lector.dispose();
            }
        } catch (IOException e) {
            throw new BusinessException("Fallo decodificando la imagen", "ERR_INVALID_IMAGE");
        }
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

    /** Cabe en el máximo y, en JPG, sin transparencia, que ese formato no sabe guardar. */
    private static BufferedImage ajustar(BufferedImage original, String formato) {
        double escala = Math.min(1, Math.min((double) MAX_ANCHO / original.getWidth(), (double) MAX_ALTO / original.getHeight()));
        boolean transparente = original.getColorModel().hasAlpha();
        if (escala == 1 && !(transparente && formato.equals("jpg"))) return original;
        int ancho = Math.max(1, (int) Math.round(original.getWidth() * escala));
        int alto = Math.max(1, (int) Math.round(original.getHeight() * escala));
        BufferedImage ajustada = new BufferedImage(ancho, alto, transparente && formato.equals("png")
                ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D lienzo = ajustada.createGraphics();
        lienzo.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        lienzo.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        lienzo.drawImage(original, 0, 0, ancho, alto, null);
        lienzo.dispose();
        return ajustada;
    }

    /** La extensión manda sobre la cabecera, que algunos clientes mandan genérica. */
    private static String tipo(String cabecera, String nombre) {
        if (nombre != null) {
            String minusculas = nombre.toLowerCase(Locale.ROOT);
            if (minusculas.endsWith(".png")) return "image/png";
            if (minusculas.endsWith(".jpg") || minusculas.endsWith(".jpeg")) return "image/jpeg";
        }
        return cabecera == null ? "image/jpeg" : cabecera.toLowerCase(Locale.ROOT);
    }
}
