package com.klu.insurance.settlement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@SpringBootTest(classes = SettlementServiceApplication.class, properties = {
        "app.jwt.secret=customer-jwt-test-secret-longer-than-32-bytes",
        "app.service-jwt.secret=separate-service-test-secret-longer-than-32-bytes",
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:settlement-security-tests;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class SettlementSecurityAndIdempotencyTests {
    private static final String CUSTOMER_SECRET = "customer-jwt-test-secret-longer-than-32-bytes";
    private static final String SERVICE_SECRET = "separate-service-test-secret-longer-than-32-bytes";

    @Autowired MockMvc mvc;
    @Autowired SettlementRepository repository;
    @Autowired SettlementService settlementService;

    @Test
    void missingOrInvalidTokenCannotCreateSettlement() throws Exception {
        mvc.perform(post("/settlements").contentType("application/json").content(body(91001)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/settlements").header("Authorization", "Bearer invalid.token.value")
                        .contentType("application/json").content(body(91002)))
                .andExpect(status().isUnauthorized());
        assertThat(repository.findByClaimId(91001L)).isEmpty();
        assertThat(repository.findByClaimId(91002L)).isEmpty();
    }

    @Test
    void customerCannotCreateSettlementDirectly() throws Exception {
        mvc.perform(post("/settlements").header("Authorization", "Bearer " + customerToken())
                        .contentType("application/json").content(body(91003)))
                .andExpect(status().isUnauthorized());
        assertThat(repository.findByClaimId(91003L)).isEmpty();
    }

    @Test
    void onlyTrustedClaimServiceCanCreateAndReadSettlements() throws Exception {
        mvc.perform(post("/settlements").header("Authorization", "Bearer " + invalidServiceToken())
                        .contentType("application/json").content(body(91004)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/settlements").header("Authorization", "Bearer " + customerTokenWithServiceRole())
                        .contentType("application/json").content(body(91009)))
                .andExpect(status().isUnauthorized());

        String serviceToken = serviceToken();
        mvc.perform(post("/settlements").header("Authorization", "Bearer " + serviceToken)
                        .contentType("application/json").content(body(91005)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutAmount").value(700.0))
                .andReturn();
        Long settlementId = repository.findByClaimId(91005L).orElseThrow().getId();

        mvc.perform(get("/settlements/91005").header("Authorization", "Bearer " + customerToken()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/settlements/91005").header("Authorization", "Bearer " + serviceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(settlementId));
    }

    @Test
    void settlementReadRequiresTrustedServiceToken() throws Exception {
        mvc.perform(get("/settlements/91005"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/settlements/91005").header("Authorization", "Bearer " + customerToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void repeatedSettlementCreateReturnsSameRecordAndPersistsOnlyOne() throws Exception {
        String token = serviceToken();
        mvc.perform(post("/settlements").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(body(91006)))
                .andExpect(status().isOk());
        Long firstId = repository.findByClaimId(91006L).orElseThrow().getId();
        String second = mvc.perform(post("/settlements").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(body(91006)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat(second).contains("\"id\":" + firstId);
        assertThat(repository.countByClaimId(91006L)).isEqualTo(1);
    }

    @Test
    void concurrentDuplicateSettlementRequestsResolveToOneRecord() throws Exception {
        long claimId = 91007L;
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Settlement> first = executor.submit(() -> createWhenReleased(claimId, ready, start));
            Future<Settlement> second = executor.submit(() -> createWhenReleased(claimId, ready, start));
            ready.await();
            start.countDown();
            Settlement firstResult = first.get();
            Settlement secondResult = second.get();
            assertThat(firstResult.getId()).isEqualTo(secondResult.getId());
            assertThat(repository.countByClaimId(claimId)).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void invalidSettlementInputIsRejectedWithoutPersistence() throws Exception {
        mvc.perform(post("/settlements").header("Authorization", "Bearer " + serviceToken())
                        .contentType("application/json")
                        .content("{\"claimId\":91008,\"claimAmount\":-1,\"deductible\":0,\"coverageLimit\":100}"))
                .andExpect(status().isBadRequest());
        assertThat(repository.findByClaimId(91008L)).isEmpty();
    }

    private Settlement createWhenReleased(long claimId, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        start.await();
        Settlement settlement = new Settlement();
        settlement.setClaimId(claimId);
        settlement.setClaimAmount(900);
        settlement.setDeductible(100);
        settlement.setCoverageLimit(800);
        return settlementService.createOrGet(settlement);
    }

    private static String body(long claimId) {
        return "{\"claimId\":" + claimId + ",\"claimAmount\":900,\"deductible\":100,\"coverageLimit\":800}";
    }

    private static String customerToken() {
        return token(CUSTOMER_SECRET, "CUSTOMER", null, null);
    }

    private static String serviceToken() {
        return token(SERVICE_SECRET, "CLAIM_SERVICE", "CLAIM-SERVICE", "SETTLEMENT-SERVICE");
    }

    private static String invalidServiceToken() {
        return token(CUSTOMER_SECRET, "CLAIM_SERVICE", "CLAIM-SERVICE", "SETTLEMENT-SERVICE");
    }

    private static String customerTokenWithServiceRole() {
        return token(CUSTOMER_SECRET, "CLAIM_SERVICE", null, null);
    }

    private static String token(String secret, String role, String issuer, String audience) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        var builder = Jwts.builder().subject(issuer == null ? "review-customer" : issuer)
                .claim("role", role).issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(120)));
        if (issuer != null) builder.issuer(issuer).audience().add(audience).and();
        return builder.signWith(key).compact();
    }
}
