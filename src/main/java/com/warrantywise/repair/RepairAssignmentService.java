package com.warrantywise.repair;

import com.warrantywise.claim.ClaimHistoryService;
import com.warrantywise.claim.ClaimStatus;
import com.warrantywise.claim.WarrantyClaim;
import com.warrantywise.claim.WarrantyClaimRepository;
import com.warrantywise.claim.WarrantyClaimService;
import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.common.exception.BusinessRuleException;
import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.common.exception.InvalidStatusTransitionException;
import com.warrantywise.common.exception.ResourceNotFoundException;
import com.warrantywise.common.exception.UnauthorizedActionException;
import com.warrantywise.notification.NotificationService;
import com.warrantywise.notification.NotificationType;
import com.warrantywise.repair.dto.AssignClaimRequest;
import com.warrantywise.repair.dto.RepairAssignmentResponse;
import com.warrantywise.repair.dto.RepairStatusUpdateRequest;
import com.warrantywise.security.CurrentUserService;
import com.warrantywise.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Coordinates assigning approved claims to service centers and tracking repair progress.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepairAssignmentService {

    private final RepairAssignmentRepository repairAssignmentRepository;
    private final ServiceCenterRepository serviceCenterRepository;
    private final ServiceCenterService serviceCenterService;
    private final WarrantyClaimService warrantyClaimService;
    private final WarrantyClaimRepository warrantyClaimRepository;
    private final ClaimHistoryService claimHistoryService;
    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;
    private final RepairAssignmentMapper repairAssignmentMapper;
    private final Clock clock;

    @Transactional
    public RepairAssignmentResponse assignClaim(UUID claimId, AssignClaimRequest request) {
        UserPrincipal admin = currentUserService.getCurrentPrincipal();
        WarrantyClaim claim = warrantyClaimService.findWithDetailsById(claimId);
        ClaimStatus previousStatus = claim.getStatus();

        if (!previousStatus.canTransitionTo(ClaimStatus.ASSIGNED)) {
            throw new InvalidStatusTransitionException(
                    "Only APPROVED claims can be assigned to a service center. Current status: " + previousStatus
            );
        }

        if (repairAssignmentRepository.existsByClaimId(claimId)) {
            throw new DuplicateResourceException("Claim " + claim.getClaimNumber() + " already has a repair assignment.");
        }

        ServiceCenter serviceCenter = serviceCenterService.findWithUserById(request.serviceCenterId());
        if (!Boolean.TRUE.equals(serviceCenter.getActive())) {
            throw new BusinessRuleException("Cannot assign claim to an inactive service center.");
        }

        String remarks = trimToNull(request.remarks());
        claim.setStatus(ClaimStatus.ASSIGNED);
        WarrantyClaim savedClaim = warrantyClaimRepository.save(claim);

        RepairAssignment assignment = RepairAssignment.builder()
                .claim(savedClaim)
                .serviceCenter(serviceCenter)
                .status(RepairStatus.ASSIGNED)
                .repairRemarks(remarks)
                .build();
        RepairAssignment savedAssignment = repairAssignmentRepository.save(assignment);

        claimHistoryService.recordTransition(
                savedClaim,
                previousStatus,
                ClaimStatus.ASSIGNED,
                admin,
                remarks != null
                        ? "Assigned to " + serviceCenter.getName() + " (" + serviceCenter.getCode() + "): " + remarks
                        : "Assigned to " + serviceCenter.getName() + " (" + serviceCenter.getCode() + ")."
        );

        notificationService.notify(
                savedClaim.getCustomer().getUserAccount(),
                savedClaim,
                "Service Center Assigned",
                "Claim " + savedClaim.getClaimNumber() + " has been assigned to " + serviceCenter.getName() + ".",
                NotificationType.REPAIR_ASSIGNED
        );
        notificationService.notify(
                serviceCenter.getUserAccount(),
                savedClaim,
                "New Repair Assigned",
                "Claim " + savedClaim.getClaimNumber() + " has been assigned to your service center.",
                NotificationType.REPAIR_ASSIGNED
        );

        log.info("Assigned claim {} to service center {}", savedClaim.getClaimNumber(), serviceCenter.getCode());
        return repairAssignmentMapper.toResponse(savedAssignment);
    }

    @Transactional(readOnly = true)
    public PagedResponse<RepairAssignmentResponse> listMyAssignedRepairs(RepairStatus status, Pageable pageable) {
        ServiceCenter serviceCenter = resolveCurrentServiceCenter();
        Page<RepairAssignment> page = status != null
                ? repairAssignmentRepository.findByServiceCenterIdAndStatus(serviceCenter.getId(), status, pageable)
                : repairAssignmentRepository.findByServiceCenterId(serviceCenter.getId(), pageable);
        return PagedResponse.from(page.map(repairAssignmentMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public RepairAssignmentResponse getMyAssignedRepair(UUID assignmentId) {
        ServiceCenter serviceCenter = resolveCurrentServiceCenter();
        RepairAssignment assignment = findWithDetailsById(assignmentId);
        enforceAssignmentOwnership(assignment, serviceCenter);
        return repairAssignmentMapper.toResponse(assignment);
    }

    @Transactional
    public RepairAssignmentResponse updateRepairStatus(UUID assignmentId, RepairStatusUpdateRequest request) {
        UserPrincipal actor = currentUserService.getCurrentPrincipal();
        ServiceCenter serviceCenter = resolveCurrentServiceCenter();
        RepairAssignment assignment = findWithDetailsById(assignmentId);
        enforceAssignmentOwnership(assignment, serviceCenter);

        RepairStatus currentRepairStatus = assignment.getStatus();
        RepairStatus targetRepairStatus = request.status();
        if (!currentRepairStatus.canTransitionTo(targetRepairStatus)) {
            throw new InvalidStatusTransitionException(
                    "Invalid repair status transition from " + currentRepairStatus + " to " + targetRepairStatus + "."
            );
        }

        WarrantyClaim claim = assignment.getClaim();
        ClaimStatus previousClaimStatus = claim.getStatus();
        ClaimStatus targetClaimStatus = targetRepairStatus.toClaimStatus();
        if (!previousClaimStatus.canTransitionTo(targetClaimStatus)) {
            throw new InvalidStatusTransitionException(
                    "Invalid claim status transition from " + previousClaimStatus + " to " + targetClaimStatus + "."
            );
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        applyRepairMilestoneTimestamp(assignment, targetRepairStatus, now);

        String remarks = trimToNull(request.remarks());
        assignment.setStatus(targetRepairStatus);
        if (remarks != null) {
            assignment.setRepairRemarks(remarks);
        }
        RepairAssignment savedAssignment = repairAssignmentRepository.save(assignment);

        claim.setStatus(targetClaimStatus);
        WarrantyClaim savedClaim = warrantyClaimRepository.save(claim);

        claimHistoryService.recordTransition(
                savedClaim,
                previousClaimStatus,
                targetClaimStatus,
                actor,
                remarks != null ? remarks : "Repair status updated to " + targetRepairStatus + "."
        );

        NotificationType notificationType = targetRepairStatus == RepairStatus.CLOSED
                ? NotificationType.CLAIM_CLOSED
                : NotificationType.REPAIR_UPDATED;
        notificationService.notify(
                savedClaim.getCustomer().getUserAccount(),
                savedClaim,
                "Repair Progress Updated",
                "Claim " + savedClaim.getClaimNumber() + " status is now " + targetClaimStatus + ".",
                notificationType
        );

        log.info("Service center {} updated assignment {} from {} to {}",
                serviceCenter.getCode(), assignmentId, currentRepairStatus, targetRepairStatus);
        return repairAssignmentMapper.toResponse(savedAssignment);
    }

    private void applyRepairMilestoneTimestamp(RepairAssignment assignment, RepairStatus targetStatus, OffsetDateTime now) {
        switch (targetStatus) {
            case IN_REPAIR -> assignment.setStartedAt(now);
            case REPAIRED -> assignment.setRepairedAt(now);
            case CLOSED -> assignment.setCompletedAt(now);
            case ASSIGNED -> {
            }
        }
    }

    private RepairAssignment findWithDetailsById(UUID assignmentId) {
        return repairAssignmentRepository.findWithDetailsById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Repair assignment not found with id: " + assignmentId));
    }

    private ServiceCenter resolveCurrentServiceCenter() {
        UserPrincipal principal = currentUserService.getCurrentPrincipal();
        return serviceCenterRepository.findByUserAccountId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Service center profile not found for authenticated user."));
    }

    private void enforceAssignmentOwnership(RepairAssignment assignment, ServiceCenter serviceCenter) {
        if (!assignment.getServiceCenter().getId().equals(serviceCenter.getId())) {
            throw new UnauthorizedActionException("You are not authorized to access or update another service center's repair.");
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
