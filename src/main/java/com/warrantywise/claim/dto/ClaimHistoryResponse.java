package com.warrantywise.claim.dto;

import com.warrantywise.claim.ClaimStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Audit trail entry DTO representing a claim status transition.
 */
public record ClaimHistoryResponse(
        UUID id,
        UUID claimId,
        ClaimStatus previousStatus,
        ClaimStatus newStatus,
        String changedBy,
        String changedByRole,
        String remarks,
        OffsetDateTime changedAt
) {
}
