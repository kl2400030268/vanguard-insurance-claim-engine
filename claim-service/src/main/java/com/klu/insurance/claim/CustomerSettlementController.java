package com.klu.insurance.claim;

import java.security.Principal;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@RestController
public class CustomerSettlementController {
    private final ClaimRepository claims;
    private final RestClient client;
    private final ServiceJwtService serviceJwtService;

    public CustomerSettlementController(ClaimRepository claims,
                                        @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder,
                                        ServiceJwtService serviceJwtService) {
        this.claims = claims;
        this.client = builder.build();
        this.serviceJwtService = serviceJwtService;
    }

    @GetMapping("/settlements/{claimId}")
    public ResponseEntity<?> getOwnedSettlement(@PathVariable Long claimId, Principal principal) {
        if (claims.findByIdAndOwnerSubject(claimId, principal.getName()).isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        try {
            Map<?, ?> settlement = client.get()
                    .uri("http://SETTLEMENT-SERVICE/settlements/{claimId}", claimId)
                    .header("Authorization", "Bearer " + serviceJwtService.createSettlementToken())
                    .retrieve()
                    .body(Map.class);
            return settlement == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(settlement);
        } catch (HttpClientErrorException.NotFound notFound) {
            return ResponseEntity.notFound().build();
        } catch (RestClientException exception) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("error", "Settlement service could not complete the request"));
        }
    }
}
