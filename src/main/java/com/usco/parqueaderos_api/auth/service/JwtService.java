package com.usco.parqueaderos_api.auth.service;

import com.usco.parqueaderos_api.auth.acceso.CuentaSesion;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;

/** Firma y lee el token de acceso. Los permisos que lleva son para el cliente: aquí mandan los de la base. */
@Service
public class JwtService {

    private static final String ROLES = "roles";
    private static final String EMPRESA = "empresaId";
    private static final String PARQUEADEROS = "parqueaderoIds";

    @Value("${app.jwt.secret}")
    private String secretKey;

    @Value("${app.jwt.access-expiration-ms:3600000}")
    private long accessExpirationMs;

    /** El correo de la cuenta. Vacío si la firma no es nuestra, venció o no es un JWT. */
    public Optional<String> leer(String token) {
        try {
            return Optional.ofNullable(
                    Jwts.parser().verifyWith(clave()).build().parseSignedClaims(token).getPayload().getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public String firmar(CuentaSesion cuenta) {
        var token = Jwts.builder()
                .claim(ROLES, cuenta.permisos().stream().map(GrantedAuthority::getAuthority).toList())
                .subject(cuenta.correo())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + accessExpirationMs));
        if (cuenta.empresaId() != null) token.claim(EMPRESA, cuenta.empresaId());
        if (!cuenta.parqueaderoIds().isEmpty()) token.claim(PARQUEADEROS, cuenta.parqueaderoIds());
        return token.signWith(clave()).compact();
    }

    public long getAccessExpirationMs() {
        return accessExpirationMs;
    }

    private SecretKey clave() {
        return Keys.hmacShaKeyFor(Base64.getDecoder().decode(secretKey));
    }
}
