package com.klu.insurance.claim;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.beans.factory.annotation.Qualifier;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/claims")
public class ClaimController {
    private static final java.util.logging.Logger LOGGER = java.util.logging.Logger.getLogger(ClaimController.class.getName());
    private final ClaimRepository repository;
    private final RestClient client;
    private final HttpServletRequest request;
    private final ServiceJwtService serviceJwtService;

    public ClaimController(ClaimRepository repository, @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder,
                           HttpServletRequest request, ServiceJwtService serviceJwtService) {
        this.repository = repository;
        this.client = builder.build();
        this.request = request;
        this.serviceJwtService = serviceJwtService;
    }

    @PostMapping
    public Claim submit(@Valid @RequestBody Claim claim, Principal principal) {
        claim.setOwnerSubject(principal.getName());
        claim.setStatus("SUBMITTED");
        claim.setReason(null);
        return repository.save(claim);
    }

    @GetMapping
    public ClaimHistoryResponse history(Principal principal) {
        List<Claim> claims = repository.findAllByOwnerSubjectOrderByIdDesc(principal.getName());
        long approved = claims.stream().filter(claim -> "APPROVED".equalsIgnoreCase(claim.getStatus())).count();
        long rejected = claims.stream().filter(claim -> "REJECTED".equalsIgnoreCase(claim.getStatus())).count();
        long pending = claims.size() - approved - rejected;
        List<ClaimHistoryResponse.ClaimItem> items = claims.stream()
                .map(claim -> new ClaimHistoryResponse.ClaimItem(claim.getId(), claim.getPolicyId(),
                        claim.getClaimType(), claim.getClaimAmount(), claim.getStatus(), claim.getPayoutAmount()))
                .toList();
        return new ClaimHistoryResponse(claims.size(), approved, rejected, pending, items);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Claim> get(@PathVariable Long id, Principal principal) {
        return repository.findByIdAndOwnerSubject(id, principal.getName()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/process")
    public ResponseEntity<?> process(@PathVariable Long id, Principal principal) {
        Claim claim = repository.findByIdAndOwnerSubject(id, principal.getName()).orElse(null);
        if (claim == null) return ResponseEntity.notFound().build();
        if ("APPROVED".equals(claim.getStatus()) && claim.getSettlementId() != null) {
            return ResponseEntity.ok(claim);
        }
        if ("REJECTED".equals(claim.getStatus())) {
            return ResponseEntity.unprocessableEntity().body(claim);
        }
        try {
            Map<?, ?> coverage = client.get()
                    .uri("http://INSURANCE-SERVICE/insurance/{id}/coverage", claim.getPolicyId())
                    .header("Authorization", request.getHeader("Authorization"))
                    .retrieve().body(Map.class);
            if (!Boolean.TRUE.equals(coverage.get("exists"))) return reject(claim, "Policy does not exist");
            if (!Boolean.TRUE.equals(coverage.get("active"))) return reject(claim, "Policy is not active");
            String policyType = String.valueOf(coverage.get("policyType"));
            if (!claim.getClaimType().equalsIgnoreCase(policyType)) return reject(claim, "Claim type is not covered by policy");
            double limit = ((Number) coverage.get("coverageLimit")).doubleValue();
            if (claim.getClaimAmount() > limit) return reject(claim, "Claim amount exceeds coverage limit");

            Map<?, ?> settlement = client.post().uri("http://SETTLEMENT-SERVICE/settlements")
                    .header("Authorization", "Bearer " + serviceJwtService.createSettlementToken())
                    .body(Map.of("claimId", claim.getId(), "claimAmount", claim.getClaimAmount(),
                            "deductible", ((Number) coverage.get("deductible")).doubleValue(), "coverageLimit", limit))
                    .retrieve().body(Map.class);
            claim.setStatus("APPROVED");
            claim.setReason("Policy coverage validated");
            claim.setSettlementId(((Number) settlement.get("id")).longValue());
            claim.setPayoutAmount(((Number) settlement.get("payoutAmount")).doubleValue());
            return ResponseEntity.ok(repository.save(claim));
        } catch (RuntimeException exception) {
            if (exception instanceof ResourceAccessException) {
                LOGGER.warning("Timed out while calling a downstream service during claim verification");
                return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT)
                        .body(Map.of("error", "Timed out while verifying the claim with a downstream service"));
            }
            if (exception instanceof RestClientException) {
                LOGGER.warning("A downstream service returned an error during claim verification: " + exception.getClass().getSimpleName());
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                        .body(Map.of("error", "A downstream service could not complete claim verification"));
            }
            LOGGER.log(java.util.logging.Level.WARNING, "Unexpected claim verification failure", exception);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("error", "Claim verification could not be completed"));
        }
    }

    private ResponseEntity<Claim> reject(Claim claim, String reason) {
        claim.setStatus("REJECTED");
        claim.setReason(reason);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(repository.save(claim));
    }
}
