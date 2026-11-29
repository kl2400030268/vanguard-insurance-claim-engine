package com.klu.insurance.settlement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

class JwtServiceTests {
    private static final String SECRET = "local-test-signing-secret-with-at-least-32-bytes";

    @Test
    void verifiesSignedTokenAndReadsSubjectAndRole() {
        JwtService service = new JwtService(SECRET);
        String token = createToken(Date.from(Instant.now().plusSeconds(60)));

        assertThat(service.username(token)).isEqualTo("review-test");
        assertThat(service.role(token)).isEqualTo("CUSTOMER");
    }

    @Test
    void rejectsInvalidSignatureAndExpiredToken() {
        JwtService service = new JwtService(SECRET);
        SecretKey wrongKey = Keys.hmacShaKeyFor("another-test-secret-with-at-least-32-bytes".getBytes(StandardCharsets.UTF_8));
        String wrongSignatureToken = createToken(Date.from(Instant.now().plusSeconds(60)), wrongKey);
        String expiredToken = createToken(Date.from(Instant.now().minusSeconds(60)));

        assertThatThrownBy(() -> service.username(wrongSignatureToken)).isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> service.username(expiredToken)).isInstanceOf(RuntimeException.class);
    }

    private String createToken(Date expiration) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return createToken(expiration, key);
    }

    private String createToken(Date expiration, SecretKey key) {
        Date now = new Date();
        return Jwts.builder().subject("review-test").claim("role", "CUSTOMER")
                .issuedAt(now).expiration(expiration).signWith(key).compact();
    }
}
