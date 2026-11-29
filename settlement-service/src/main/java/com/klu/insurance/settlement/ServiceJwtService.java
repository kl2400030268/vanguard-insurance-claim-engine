package com.klu.insurance.settlement;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class ServiceJwtService {
    private final SecretKey key;

    public ServiceJwtService(@Value("${app.service-jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public boolean isTrustedClaimService(String token) {
        try {
            var claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer("CLAIM-SERVICE")
                    .requireAudience("SETTLEMENT-SERVICE")
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return "CLAIM-SERVICE".equals(claims.getSubject())
                    && "CLAIM_SERVICE".equals(claims.get("role", String.class));
        } catch (RuntimeException exception) {
            return false;
        }
    }
}
