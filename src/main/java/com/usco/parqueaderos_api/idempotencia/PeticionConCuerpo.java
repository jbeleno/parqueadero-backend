package com.usco.parqueaderos_api.idempotencia;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Lee el cuerpo entero para sacarle la huella y lo deja listo para que el controlador lo lea otra vez. */
class PeticionConCuerpo extends HttpServletRequestWrapper {

    private final byte[] cuerpo;

    PeticionConCuerpo(HttpServletRequest peticion) throws IOException {
        super(peticion);
        cuerpo = peticion.getInputStream().readAllBytes();
    }

    String huella() {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update((getMethod() + ' ' + getRequestURI() + '?' + getQueryString() + '\n').getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(sha.digest(cuerpo));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public BufferedReader getReader() {
        Charset charset = getCharacterEncoding() == null ? StandardCharsets.UTF_8 : Charset.forName(getCharacterEncoding());
        return new BufferedReader(new InputStreamReader(getInputStream(), charset));
    }

    @Override
    public ServletInputStream getInputStream() {
        ByteArrayInputStream datos = new ByteArrayInputStream(cuerpo);
        return new ServletInputStream() {
            @Override public int read() { return datos.read(); }
            @Override public boolean isFinished() { return datos.available() == 0; }
            @Override public boolean isReady() { return true; }
            @Override public void setReadListener(ReadListener escucha) { throw new UnsupportedOperationException(); }
        };
    }
}
