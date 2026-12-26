package com.usco.parqueaderos_api.auth.service;

import com.usco.parqueaderos_api.auth.filter.JwtAuthDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/** Firma y lee el token de acceso. El token lleva la empresa y los parqueaderos asignados de quien entra. */
@Service
public class JwtService {

    private static final String ROLES = "roles";
    private static final String EMPRESA = "empresaId";
    private static final String PARQUEADEROS = "parqueaderoIds";

    @Value("${app.jwt.secret}")
    private String secretKey;

    @Value("${app.jwt.access-expiration-ms:3600000}")
    private long accessExpirationMs;

    public record TokenLeido(String correo, JwtAuthDetails detalles) {}

    /** Vacío si la firma no es nuestra, venció o no es un JWT. */
    public Optional<TokenLeido> leer(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(clave()).build().parseSignedClaims(token).getPayload();
            if (claims.getSubject() == null) return Optional.empty();
            return Optional.of(new TokenLeido(claims.getSubject(),
                    new JwtAuthDetails(numero(claims.get(EMPRESA)), numeros(claims.get(PARQUEADEROS)))));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public String generateToken(UserDetails userDetails, Long empresaId, List<Long> parqueaderoIds) {
        var token = Jwts.builder()
                .claim(ROLES, userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList())
                .subject(userDetails.getUsername())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + accessExpirationMs));
        if (empresaId != null) token.claim(EMPRESA, empresaId);
        if (parqueaderoIds != null && !parqueaderoIds.isEmpty()) token.claim(PARQUEADEROS, parqueaderoIds);
        return token.signWith(clave()).compact();
    }

    public long getAccessExpirationMs() {
        return accessExpirationMs;
    }

    private SecretKey clave() {
        return Keys.hmacShaKeyFor(Base64.getDecoder().decode(secretKey));
    }

    private static Long numero(Object claim) {
        return claim instanceof Number n ? n.longValue() : null;
    }

    private static List<Long> numeros(Object claim) {
        if (!(claim instanceof List<?> lista)) return List.of();
        return lista.stream().filter(Number.class::isInstance).map(JwtService::numero).toList();
    }
}
