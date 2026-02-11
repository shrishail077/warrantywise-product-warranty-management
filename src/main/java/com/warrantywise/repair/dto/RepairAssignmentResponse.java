package com.warrantywise.repair.dto;

import com.warrantywise.claim.ClaimStatus;
import com.warrantywise.repair.RepairStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * API representation of a repair assignment linked to a warranty claim and service center.
 */
public record RepairAssignmentResponse(
        UUID id,
        UUID claimId,
        String claimNumber,
        ClaimStatus claimStatus,
        String serialNumber,
        String productName,
        String customerName,
        String issueDescription,
        UUID serviceCenterId,
        String serviceCenterCode,
        String serviceCenterName,
        RepairStatus status,
        String repairRemarks,
        OffsetDateTime assignedAt,
        OffsetDateTime startedAt,
        OffsetDateTime repairedAt,
        OffsetDateTime completedAt,
        OffsetDateTime updatedAt
) {
}
