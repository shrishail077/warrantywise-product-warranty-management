package com.warrantywise.claim.dto;

import com.warrantywise.claim.ClaimStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * API representation of a warranty claim without exposing persistence entities.
 */
public record ClaimResponse(
        UUID id,
        String claimNumber,
        UUID registrationId,
        String serialNumber,
        UUID productId,
        String productName,
        UUID customerId,
        String customerName,
        LocalDate warrantyExpiryDate,
        String issueDescription,
        ClaimStatus status,
        String adminRemarks,
        String rejectionReason,
        OffsetDateTime submittedAt,
        OffsetDateTime updatedAt,
        List<ClaimHistoryResponse> history
) {
}
