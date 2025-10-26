package edu.nu.owaspapivulnlab.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    // Prefer environment variable APP_JWT_SECRET if present, otherwise fallback to app.jwt.secret
    @Value("${APP_JWT_SECRET:${app.jwt.secret}}")
    private String secret;

    @Value("${app.jwt.ttl_ms}")
    private long ttl;

    @Value("${app.jwt.issuer:owasp-api-vuln-lab}")
    private String issuer;

    @Value("${app.jwt.audience:owasp-api-clients}")
    private String audience;

    // Minimum secret key length for security
    private static final int MIN_SECRET_LENGTH = 32;

    public String issue(String subject, Map<String, Object> claims) {
        // Validate secret key strength
        if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
            log.error("JWT secret key is too weak or null. Minimum length required: {}", MIN_SECRET_LENGTH);
            throw new IllegalArgumentException("JWT secret key is too weak");
        }

        // Validate TTL is reasonable (not too long)
        if (ttl > 3600000) { // 1 hour in milliseconds
            log.warn("JWT TTL is very long: {} ms. Consider using shorter TTL for better security", ttl);
        }

        Date now = new Date();
        Date expiry = new Date(now.getTime() + ttl);
        
        try {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

            return Jwts.builder()
                .setSubject(subject)
                .setIssuer(issuer)
                .setAudience(audience)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .addClaims(claims)
                .signWith(key)
                .compact();
        } catch (Exception e) {
            log.error("Failed to create JWT token", e);
            throw new RuntimeException("Failed to create JWT token", e);
        }
    }

    /**
     * Validates a JWT token with strict security checks
     */
    public boolean validateToken(String token) {
        try {
            if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
                log.error("JWT secret key is too weak for validation");
                return false;
            }

            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            
            Jwts.parserBuilder()
                .setSigningKey(key)
                .requireIssuer(issuer)
                .requireAudience(audience)
                .build()
                .parseClaimsJws(token);
            
            return true;
        } catch (Exception e) {
            log.warn("JWT token validation failed: {}", e.getMessage());
            return false;
        }
    }
}