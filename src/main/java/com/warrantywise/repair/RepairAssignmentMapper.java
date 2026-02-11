package com.warrantywise.repair;

import com.warrantywise.repair.dto.RepairAssignmentResponse;
import org.springframework.stereotype.Component;

/**
 * Maps {@link RepairAssignment} entities to API response DTOs.
 */
@Component
public class RepairAssignmentMapper {

    public RepairAssignmentResponse toResponse(RepairAssignment assignment) {
        return new RepairAssignmentResponse(
                assignment.getId(),
                assignment.getClaim().getId(),
                assignment.getClaim().getClaimNumber(),
                assignment.getClaim().getStatus(),
                assignment.getClaim().getRegistration().getSerialNumber(),
                assignment.getClaim().getRegistration().getProduct().getName(),
                assignment.getClaim().getCustomer().getFullName(),
                assignment.getClaim().getIssueDescription(),
                assignment.getServiceCenter().getId(),
                assignment.getServiceCenter().getCode(),
                assignment.getServiceCenter().getName(),
                assignment.getStatus(),
                assignment.getRepairRemarks(),
                assignment.getAssignedAt(),
                assignment.getStartedAt(),
                assignment.getRepairedAt(),
                assignment.getCompletedAt(),
                assignment.getUpdatedAt()
        );
    }
}
