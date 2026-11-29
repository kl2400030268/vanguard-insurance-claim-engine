package com.klu.insurance.claim;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import java.security.Principal;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ClaimControllerTests {
    @Mock ClaimRepository repository;
    @Mock RestClient.Builder builder;
    @Mock RestClient client;
    @Mock HttpServletRequest request;
    @Mock ServiceJwtService serviceJwtService;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        when(builder.build()).thenReturn(client);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new ClaimController(repository, builder, request, serviceJwtService))
                .setControllerAdvice(new ApiExceptionHandler()).setValidator(validator).build();
    }

    @Test
    void submitsClaimAndSetsSubmittedState() throws Exception {
        when(repository.save(any(Claim.class))).thenAnswer(call -> call.getArgument(0));
        mvc.perform(post("/claims").contentType("application/json")
                        .principal(principal())
                        .content("{\"policyId\":1001,\"claimType\":\"HEALTH\",\"claimAmount\":850,\"ownerSubject\":\"other-customer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.policyId").value(1001));
        org.mockito.ArgumentCaptor<Claim> saved = org.mockito.ArgumentCaptor.forClass(Claim.class);
        verify(repository).save(saved.capture());
        org.assertj.core.api.Assertions.assertThat(saved.getValue().getOwnerSubject()).isEqualTo("customer-a");
    }

    @Test
    void rejectsClaimWithNonPositiveAmount() throws Exception {
        mvc.perform(post("/claims").contentType("application/json")
                        .principal(principal())
                        .content("{\"policyId\":1001,\"claimType\":\"HEALTH\",\"claimAmount\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"));
        verify(repository, never()).save(any(Claim.class));
    }

    @Test
    void missingClaimReturnsNotFound() throws Exception {
        when(repository.findByIdAndOwnerSubject(42L, "customer-a")).thenReturn(Optional.empty());
        mvc.perform(get("/claims/42").principal(principal())).andExpect(status().isNotFound());
    }

    @Test
    void historyReturnsOnlyPrincipalClaimsAndCorrectStatistics() throws Exception {
        Claim approved = claim(3L);
        approved.setStatus("APPROVED");
        approved.setPayoutAmount(700);
        Claim rejected = claim(2L);
        rejected.setStatus("REJECTED");
        Claim pending = claim(1L);
        when(repository.findAllByOwnerSubjectOrderByIdDesc("customer-a"))
                .thenReturn(List.of(approved, rejected, pending));

        mvc.perform(get("/claims").principal(principal()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClaims").value(3))
                .andExpect(jsonPath("$.approved").value(1))
                .andExpect(jsonPath("$.rejected").value(1))
                .andExpect(jsonPath("$.pending").value(1))
                .andExpect(jsonPath("$.claims[0].claimId").value(3))
                .andExpect(jsonPath("$.claims[0].payoutAmount").value(700))
                .andExpect(jsonPath("$.claims[0].ownerSubject").doesNotExist());
        verify(repository).findAllByOwnerSubjectOrderByIdDesc("customer-a");
    }

    @Test
    void historyIsEmptyWhenPrincipalHasNoOwnedClaims() throws Exception {
        when(repository.findAllByOwnerSubjectOrderByIdDesc("customer-a")).thenReturn(List.of());
        mvc.perform(get("/claims").principal(principal()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClaims").value(0))
                .andExpect(jsonPath("$.claims").isEmpty());
    }

    @Test
    void anotherOwnersClaimCannotBeReadOrProcessed() throws Exception {
        when(repository.findByIdAndOwnerSubject(88L, "customer-a")).thenReturn(Optional.empty());
        mvc.perform(get("/claims/88").principal(principal())).andExpect(status().isNotFound());
        mvc.perform(post("/claims/88/process").principal(principal())).andExpect(status().isNotFound());
        verify(client, never()).get();
        verify(client, never()).post();
    }

    @Test
    void processApprovesCoveredClaimAndForwardsAuthorizationToBothServices() throws Exception {
        when(serviceJwtService.createSettlementToken()).thenReturn("claim-service-token");
        Claim claim = claim(99L);
        when(repository.findByIdAndOwnerSubject(99L, "customer-a")).thenReturn(Optional.of(claim));
        when(repository.save(any(Claim.class))).thenAnswer(call -> call.getArgument(0));
        when(request.getHeader("Authorization")).thenReturn("Bearer test-token");

        RestClient.RequestHeadersUriSpec getSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestBodyUriSpec postSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.ResponseSpec response = mock(RestClient.ResponseSpec.class);
        doReturn(getSpec).when(client).get();
        doReturn(getSpec).when(getSpec).uri(anyString(), any(Object[].class));
        doReturn(getSpec).when(getSpec).header(eq("Authorization"), eq("Bearer test-token"));
        when(getSpec.retrieve()).thenReturn(response);
        when(client.post()).thenReturn(postSpec);
        when(postSpec.uri(anyString(), any(Object[].class))).thenReturn(postSpec);
        when(postSpec.header(eq("Authorization"), eq("Bearer claim-service-token"))).thenReturn(postSpec);
        doReturn(postSpec).when(postSpec).body(any(Map.class));
        when(postSpec.retrieve()).thenReturn(response);
        when(response.body(Map.class)).thenReturn(
                Map.of("exists", true, "active", true, "policyType", "HEALTH", "coverageLimit", 1000, "deductible", 100),
                Map.of("id", 501, "payoutAmount", 750));

        mvc.perform(post("/claims/99/process").principal(principal()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.settlementId").value(501))
                .andExpect(jsonPath("$.payoutAmount").value(750));

        verify(getSpec).header("Authorization", "Bearer test-token");
        verify(postSpec).header("Authorization", "Bearer claim-service-token");
    }

    @Test
    void repeatedProcessingOfApprovedClaimReturnsExistingSettlementWithoutDownstreamCalls() throws Exception {
        Claim claim = claim(103L);
        claim.setStatus("APPROVED");
        claim.setSettlementId(777L);
        claim.setPayoutAmount(650);
        when(repository.findByIdAndOwnerSubject(103L, "customer-a")).thenReturn(Optional.of(claim));

        mvc.perform(post("/claims/103/process").principal(principal()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settlementId").value(777))
                .andExpect(jsonPath("$.payoutAmount").value(650));

        verify(client, never()).get();
        verify(client, never()).post();
        verify(repository, never()).save(any(Claim.class));
        verify(serviceJwtService, never()).createSettlementToken();
    }

    @Test
    void repeatedProcessingOfRejectedClaimReturnsExistingRejectionWithoutDownstreamCalls() throws Exception {
        Claim claim = claim(104L);
        claim.setStatus("REJECTED");
        claim.setReason("Policy is not active");
        when(repository.findByIdAndOwnerSubject(104L, "customer-a")).thenReturn(Optional.of(claim));

        mvc.perform(post("/claims/104/process").principal(principal()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("Policy is not active"));

        verify(client, never()).get();
        verify(client, never()).post();
        verify(repository, never()).save(any(Claim.class));
    }

    @Test
    void processRejectsClaimWhenInsurancePolicyIsInactive() throws Exception {
        Claim claim = claim(100L);
        when(repository.findByIdAndOwnerSubject(100L, "customer-a")).thenReturn(Optional.of(claim));
        when(repository.save(any(Claim.class))).thenAnswer(call -> call.getArgument(0));
        when(request.getHeader("Authorization")).thenReturn("Bearer test-token");
        RestClient.RequestHeadersUriSpec getSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.ResponseSpec response = mock(RestClient.ResponseSpec.class);
        doReturn(getSpec).when(client).get();
        doReturn(getSpec).when(getSpec).uri(anyString(), any(Object[].class));
        doReturn(getSpec).when(getSpec).header(eq("Authorization"), eq("Bearer test-token"));
        when(getSpec.retrieve()).thenReturn(response);
        when(response.body(Map.class)).thenReturn(Map.of("exists", true, "active", false));

        mvc.perform(post("/claims/100/process").principal(principal()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reason").value("Policy is not active"));

        verify(client, never()).post();
    }

    @Test
    void downstreamTimeoutReturnsGatewayTimeoutWithoutMislabelingClaimAsRejected() throws Exception {
        Claim claim = claim(101L);
        when(repository.findByIdAndOwnerSubject(101L, "customer-a")).thenReturn(Optional.of(claim));
        when(request.getHeader("Authorization")).thenReturn("Bearer test-token");
        RestClient.RequestHeadersUriSpec getSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.ResponseSpec response = mock(RestClient.ResponseSpec.class);
        doReturn(getSpec).when(client).get();
        doReturn(getSpec).when(getSpec).uri(anyString(), any(Object[].class));
        doReturn(getSpec).when(getSpec).header(eq("Authorization"), eq("Bearer test-token"));
        when(getSpec.retrieve()).thenReturn(response);
        doThrow(new ResourceAccessException("test timeout")).when(response).body(Map.class);

        mvc.perform(post("/claims/101/process").principal(principal()))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.error").value("Timed out while verifying the claim with a downstream service"));

        verify(repository, never()).save(any(Claim.class));
        org.assertj.core.api.Assertions.assertThat(claim.getStatus()).isEqualTo("SUBMITTED");
    }

    @Test
    void downstreamServiceErrorReturnsBadGatewayWithoutExposingInternalDetails() throws Exception {
        Claim claim = claim(102L);
        when(repository.findByIdAndOwnerSubject(102L, "customer-a")).thenReturn(Optional.of(claim));
        when(request.getHeader("Authorization")).thenReturn("Bearer test-token");
        RestClient.RequestHeadersUriSpec getSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.ResponseSpec response = mock(RestClient.ResponseSpec.class);
        doReturn(getSpec).when(client).get();
        doReturn(getSpec).when(getSpec).uri(anyString(), any(Object[].class));
        doReturn(getSpec).when(getSpec).header(eq("Authorization"), eq("Bearer test-token"));
        when(getSpec.retrieve()).thenReturn(response);
        doThrow(new RestClientException("internal downstream detail")).when(response).body(Map.class);

        mvc.perform(post("/claims/102/process").principal(principal()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("A downstream service could not complete claim verification"));

        org.assertj.core.api.Assertions.assertThat(claim.getStatus()).isEqualTo("SUBMITTED");
    }

    private Claim claim(long id) {
        Claim claim = new Claim();
        ReflectionTestUtils.setField(claim, "id", id);
        claim.setPolicyId(1001L);
        claim.setClaimType("HEALTH");
        claim.setClaimAmount(850);
        claim.setStatus("SUBMITTED");
        claim.setOwnerSubject("customer-a");
        return claim;
    }

    private Principal principal() { return () -> "customer-a"; }
}
