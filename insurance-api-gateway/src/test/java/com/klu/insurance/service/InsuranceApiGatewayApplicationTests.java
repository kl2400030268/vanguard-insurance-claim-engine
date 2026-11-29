package com.klu.insurance.service;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

@SpringBootTest(properties = {
        "app.jwt.secret=review-two-test-secret-with-more-than-32-bytes",
        "eureka.client.enabled=false"
})
@WebAppConfiguration
class InsuranceApiGatewayApplicationTests {
    private static final String TEST_SECRET = "review-two-test-secret-with-more-than-32-bytes";

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private Environment environment;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity()).build();
    }

    @Test
    void protectedRoutesRejectRequestsWithoutToken() throws Exception {
        mockMvc.perform(get("/insurance"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedRoutesRejectMalformedBearerTokens() throws Exception {
        mockMvc.perform(get("/insurance").header("Authorization", "Bearer not.a.valid.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedRoutesRejectValidTokensWithInsufficientRole() throws Exception {
        mockMvc.perform(get("/insurance").header("Authorization", "Bearer " + tokenWithRole("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void protectedRoutesRejectExpiredTokens() throws Exception {
        mockMvc.perform(get("/insurance").header("Authorization", "Bearer " + expiredToken()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotCreateSettlementThroughGateway() throws Exception {
        mockMvc.perform(post("/settlements")
                        .header("Authorization", "Bearer " + tokenWithRole("CUSTOMER"))
                        .contentType(APPLICATION_JSON)
                        .content("{\"claimId\":901,\"claimAmount\":100,\"deductible\":0,\"coverageLimit\":100}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void routesUseEurekaServiceIdsForAllBusinessServices() {
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[0].uri"))
                .isEqualTo("lb://INSURANCE-SERVICE");
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[1].uri"))
                .isEqualTo("lb://AUTH-SERVICE");
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[2].uri"))
                .isEqualTo("lb://CLAIM-SERVICE");
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[3].uri"))
                .isEqualTo("lb://SETTLEMENT-SERVICE");
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[3].predicates[1]"))
                .isEqualTo("Method=POST");
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[4].uri"))
                .isEqualTo("lb://CLAIM-SERVICE");
        org.assertj.core.api.Assertions.assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[4].predicates[1]"))
                .isEqualTo("Method=GET");
    }

    private static String tokenWithRole(String role) {
        SecretKey key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
        Date now = new Date();
        return Jwts.builder().subject("review-test").claim("role", role)
                .issuedAt(now).expiration(new Date(now.getTime() + 60_000)).signWith(key).compact();
    }

    private static String expiredToken() {
        SecretKey key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
        Date expired = Date.from(Instant.now().minusSeconds(120));
        return Jwts.builder().subject("review-test").claim("role", "CUSTOMER")
                .issuedAt(Date.from(Instant.now().minusSeconds(180))).expiration(expired).signWith(key).compact();
    }
}
