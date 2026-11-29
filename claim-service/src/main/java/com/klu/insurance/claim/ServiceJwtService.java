package com.klu.insurance.claim;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class ServiceJwtService {
    private static final Duration TOKEN_LIFETIME = Duration.ofSeconds(60);
    private final SecretKey key;
    private final Clock clock;

    @Autowired
    public ServiceJwtService(@Value("${app.service-jwt.secret}") String secret) {
        this(secret, Clock.systemUTC());
    }

    ServiceJwtService(String secret, Clock clock) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.clock = clock;
    }

    public String createSettlementToken() {
        Date now = Date.from(clock.instant());
        return Jwts.builder()
                .subject("CLAIM-SERVICE")
                .issuer("CLAIM-SERVICE")
                .audience().add("SETTLEMENT-SERVICE").and()
                .claim("role", "CLAIM_SERVICE")
                .issuedAt(now)
                .expiration(Date.from(clock.instant().plus(TOKEN_LIFETIME)))
                .signWith(key)
                .compact();
    }
}
