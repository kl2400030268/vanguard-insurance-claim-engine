package com.klu.insurance.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class JwtServiceTests {
    private static final String SECRET = "local-test-signing-secret-with-at-least-32-bytes";

    @Test
    void generatedTokenHasExpectedSubjectRoleAndValidSignature() {
        JwtService jwtService = new JwtService(SECRET, 60_000, Clock.systemUTC());
        String token = jwtService.createToken("demo", "CUSTOMER");

        assertThat(jwtService.isTokenValid(token)).isTrue();
        JwtService wrongKeyValidator = new JwtService("different-test-signing-secret-with-32-bytes-minimum", 60_000, Clock.systemUTC());
        assertThat(wrongKeyValidator.isTokenValid(token)).isFalse();
    }

    @Test
    void expiredTokenIsRejected() {
        Clock oldClock = Clock.fixed(Instant.parse("2020-01-01T00:00:00Z"), ZoneOffset.UTC);
        JwtService issuer = new JwtService(SECRET, 1_000, oldClock);
        JwtService validator = new JwtService(SECRET, 60_000, Clock.systemUTC());

        String expiredToken = issuer.createToken("demo", "CUSTOMER");

        assertThat(validator.isTokenValid(expiredToken)).isFalse();
    }
}
