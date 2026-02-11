package com.warrantywise.claim;

import com.warrantywise.claim.dto.ClaimHistoryResponse;
import com.warrantywise.claim.dto.ClaimResponse;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Maps {@link WarrantyClaim} and {@link ClaimHistory} entities to API DTOs.
 */
@Component
public class ClaimMapper {

    public ClaimResponse toSummaryResponse(WarrantyClaim claim) {
        return toResponse(claim, List.of());
    }

    public ClaimResponse toResponse(WarrantyClaim claim, List<ClaimHistory> historyEntries) {
        List<ClaimHistoryResponse> historyDtos = historyEntries.stream()
                .map(this::toHistoryResponse)
                .toList();

        return new ClaimResponse(
                claim.getId(),
                claim.getClaimNumber(),
                claim.getRegistration().getId(),
                claim.getRegistration().getSerialNumber(),
                claim.getRegistration().getProduct().getId(),
                claim.getRegistration().getProduct().getName(),
                claim.getCustomer().getId(),
                claim.getCustomer().getFullName(),
                claim.getRegistration().getWarrantyExpiryDate(),
                claim.getIssueDescription(),
                claim.getStatus(),
                claim.getAdminRemarks(),
                claim.getRejectionReason(),
                claim.getSubmittedAt(),
                claim.getUpdatedAt(),
                historyDtos
        );
    }

    public ClaimHistoryResponse toHistoryResponse(ClaimHistory history) {
        return new ClaimHistoryResponse(
                history.getId(),
                history.getClaim().getId(),
                history.getPreviousStatus(),
                history.getNewStatus(),
                history.getChangedBy(),
                history.getChangedByRole(),
                history.getRemarks(),
                history.getChangedAt()
        );
    }
}
