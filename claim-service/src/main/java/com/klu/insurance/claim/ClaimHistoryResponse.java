package com.klu.insurance.claim;

import java.util.List;

public record ClaimHistoryResponse(long totalClaims, long approved, long rejected, long pending,
                                   List<ClaimItem> claims) {
    public record ClaimItem(Long claimId, Long policyId, String claimType, double claimAmount,
                            String status, double payoutAmount) { }
}
