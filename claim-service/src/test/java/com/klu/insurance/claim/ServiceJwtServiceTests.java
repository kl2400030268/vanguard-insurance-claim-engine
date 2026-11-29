package com.klu.insurance.claim;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

class ServiceJwtServiceTests {
    private static final String SECRET = "separate-service-test-secret-longer-than-32-bytes";

    @Test
    void createsShortLivedSettlementAudienceTokenSignedWithServiceSecret() {
        Instant now = Instant.parse("2026-11-29T10:00:00Z");
        ServiceJwtService service = new ServiceJwtService(SECRET, Clock.fixed(now, ZoneOffset.UTC));
        String token = service.createSettlementToken();
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();

        assertThat(claims.getSubject()).isEqualTo("CLAIM-SERVICE");
        assertThat(claims.getIssuer()).isEqualTo("CLAIM-SERVICE");
        assertThat(claims.getAudience()).containsExactly("SETTLEMENT-SERVICE");
        assertThat(claims.get("role", String.class)).isEqualTo("CLAIM_SERVICE");
        assertThat(claims.getExpiration().toInstant()).isEqualTo(now.plusSeconds(60));
    }
}
