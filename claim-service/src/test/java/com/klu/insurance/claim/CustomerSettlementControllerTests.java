package com.klu.insurance.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

class CustomerSettlementControllerTests {
    private ClaimRepository claims;
    private RestClient.Builder builder;
    private RestClient client;
    private ServiceJwtService serviceJwtService;
    private CustomerSettlementController controller;

    @BeforeEach
    void setUp() {
        claims = mock(ClaimRepository.class);
        builder = mock(RestClient.Builder.class);
        client = mock(RestClient.class);
        serviceJwtService = mock(ServiceJwtService.class);
        when(builder.build()).thenReturn(client);
        controller = new CustomerSettlementController(claims, builder, serviceJwtService);
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void ownerCanRetrieveSettlementUsingTrustedServiceToken() {
        when(claims.findByIdAndOwnerSubject(42L, "customer-a")).thenReturn(Optional.of(new Claim()));
        when(serviceJwtService.createSettlementToken()).thenReturn("trusted-claim-service-token");

        RestClient.RequestHeadersUriSpec getSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.ResponseSpec response = mock(RestClient.ResponseSpec.class);
        when(client.get()).thenReturn(getSpec);
        when(getSpec.uri(anyString(), any(Object[].class))).thenReturn(getSpec);
        when(getSpec.header(eq("Authorization"), eq("Bearer trusted-claim-service-token"))).thenReturn(getSpec);
        when(getSpec.retrieve()).thenReturn(response);
        when(response.body(Map.class)).thenReturn(Map.of(
                "id", 7, "claimId", 42, "claimAmount", 900.0, "payoutAmount", 700.0, "status", "PAID"));

        var result = controller.getOwnedSettlement(42L, principal("customer-a"));

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(Map.of(
                "id", 7, "claimId", 42, "claimAmount", 900.0, "payoutAmount", 700.0, "status", "PAID"));
        verify(claims).findByIdAndOwnerSubject(42L, "customer-a");
        verify(getSpec).header("Authorization", "Bearer trusted-claim-service-token");
    }

    @Test
    void anotherCustomerGetsNotFoundAndSettlementServiceIsNotCalled() {
        when(claims.findByIdAndOwnerSubject(42L, "customer-b")).thenReturn(Optional.empty());

        var result = controller.getOwnedSettlement(42L, principal("customer-b"));

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        verify(client, never()).get();
        verify(serviceJwtService, never()).createSettlementToken();
    }

    private static Principal principal(String subject) {
        return () -> subject;
    }
}
