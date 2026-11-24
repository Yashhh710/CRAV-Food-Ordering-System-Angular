package com.royalfare.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Access / refresh JWTs (HS256), same payload and lifetimes as the original server. */
@Service
public class JwtService {
    private final SecretKey accessKey, refreshKey;
    private final long accessMs, refreshMs;

    public JwtService(@Value("${app.jwt.secret:}") String secret,
                      @Value("${app.jwt.refresh-secret:}") String refreshSecret,
                      @Value("${app.jwt.expires-in:1d}") String expiresIn,
                      @Value("${app.jwt.refresh-expires-in:7d}") String refreshExpiresIn) {
        if (secret == null || secret.trim().length() < 32) {
            throw new IllegalStateException("FATAL: JWT_SECRET environment variable is missing or shorter than 32 characters (256-bit). Please configure a strong JWT_SECRET.");
        }
        if (refreshSecret == null || refreshSecret.trim().length() < 32) {
            throw new IllegalStateException("FATAL: JWT_REFRESH_SECRET environment variable is missing or shorter than 32 characters (256-bit). Please configure a strong JWT_REFRESH_SECRET.");
        }
        if (secret.trim().equals(refreshSecret.trim())) {
            throw new IllegalStateException("FATAL: JWT_SECRET and JWT_REFRESH_SECRET must be independently configured and cannot be identical.");
        }

        this.accessKey = Keys.hmacShaKeyFor(secret.trim().getBytes(StandardCharsets.UTF_8));
        this.refreshKey = Keys.hmacShaKeyFor(refreshSecret.trim().getBytes(StandardCharsets.UTF_8));
        this.accessMs = parse(expiresIn, 86_400_000L);
        this.refreshMs = parse(refreshExpiresIn, 7 * 86_400_000L);
    }

    private static long parse(String v, long dflt) {
        Matcher m = Pattern.compile("^(\\d+)\\s*([smhd]?)$").matcher(v == null ? "" : v.trim());
        if (!m.matches()) return dflt;
        long n = Long.parseLong(m.group(1));
        return switch (m.group(2)) {
            case "s" -> n * 1000L;
            case "m" -> n * 60_000L;
            case "h" -> n * 3_600_000L;
            case "d", "" -> n * 86_400_000L;
            default -> dflt;
        };
    }

    public String sign(String userId, String email, boolean refresh) {
        long ttl = refresh ? refreshMs : accessMs;
        return Jwts.builder()
            .claims(Map.of("userId", userId, "email", email == null ? "" : email))
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + ttl))
            .signWith(refresh ? refreshKey : accessKey, Jwts.SIG.HS256)
            .compact();
    }

    /** Returns the user id carried by a valid token, otherwise null. */
    public String verify(String token, boolean refresh) {
        try {
            Claims c = Jwts.parser().verifyWith(refresh ? refreshKey : accessKey).build().parseSignedClaims(token).getPayload();
            Object id = c.get("userId");
            return id == null ? null : String.valueOf(id);
        } catch (Exception e) {
            return null;
        }
    }
}
