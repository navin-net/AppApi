package org.example.appapi.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import org.example.appapi.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey signingKey;
    @Getter
    private final long expiryMinutes;
    private final String issuer;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiry-minutes:60}") long expiryMinutes,
            @Value("${app.jwt.issuer:appapi}") String issuer
    ) {
        this.signingKey = buildKey(secret);
        this.expiryMinutes = expiryMinutes;
        this.issuer = issuer;
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expiryMinutes * 60);

        return Jwts.builder()
                .issuer(issuer)
                .subject(user.getUsername())
                .claim("uid", user.getId())
                .claim("role", user.getRole() != null ? user.getRole().getName() : null)
                .claim("tv", user.getTokenVersion() == null ? 0 : user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public Integer extractTokenVersion(String token) {
        Object tv = extractAllClaims(token).get("tv");
        if (tv instanceof Integer i) return i;
        if (tv instanceof Number n) return n.intValue();
        return null;
    }

    public boolean isTokenValid(String token, UserDetails userDetails, User user) {
        try {
            Claims claims = extractAllClaims(token);
            String username = claims.getSubject();
            Integer tokenVersion = extractTokenVersion(token);
            Integer currentVersion = user.getTokenVersion() == null ? 0 : user.getTokenVersion();
            return username != null
                    && username.equalsIgnoreCase(userDetails.getUsername())
                    && tokenVersion != null
                    && tokenVersion.equals(currentVersion)
                    && claims.getExpiration() != null
                    && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey buildKey(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT secret is missing. Set app.jwt.secret / JWT_SECRET.");
        }
        byte[] keyBytes;
        try {
            // Prefer base64-encoded secrets.
            keyBytes = Decoders.BASE64.decode(secret.trim());
        } catch (RuntimeException ex) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT secret must be at least 256 bits (32 bytes). Use a longer random secret.");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
