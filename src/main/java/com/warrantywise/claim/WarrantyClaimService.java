package com.warrantywise.claim;

import com.warrantywise.claim.dto.ClaimApproveRequest;
import com.warrantywise.claim.dto.ClaimHistoryResponse;
import com.warrantywise.claim.dto.ClaimRejectRequest;
import com.warrantywise.claim.dto.ClaimResponse;
import com.warrantywise.claim.dto.ClaimSubmitRequest;
import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.common.exception.InvalidStatusTransitionException;
import com.warrantywise.common.exception.ResourceNotFoundException;
import com.warrantywise.common.exception.UnauthorizedActionException;
import com.warrantywise.common.exception.WarrantyExpiredException;
import com.warrantywise.customer.Customer;
import com.warrantywise.customer.CustomerService;
import com.warrantywise.notification.NotificationService;
import com.warrantywise.notification.NotificationType;
import com.warrantywise.registration.ProductRegistration;
import com.warrantywise.registration.ProductRegistrationService;
import com.warrantywise.registration.WarrantyCalculator;
import com.warrantywise.repair.RepairAssignment;
import com.warrantywise.repair.RepairAssignmentRepository;
import com.warrantywise.repair.ServiceCenter;
import com.warrantywise.repair.ServiceCenterRepository;
import com.warrantywise.security.CurrentUserService;
import com.warrantywise.security.UserPrincipal;
import com.warrantywise.security.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * Manages warranty claim submission, eligibility validation, admin review, and tracking.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WarrantyClaimService {

    private static final DateTimeFormatter CLAIM_DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;

    private final WarrantyClaimRepository claimRepository;
    private final ProductRegistrationService registrationService;
    private final CustomerService customerService;
    private final CurrentUserService currentUserService;
    private final WarrantyCalculator warrantyCalculator;
    private final ClaimHistoryService claimHistoryService;
    private final NotificationService notificationService;
    private final ServiceCenterRepository serviceCenterRepository;
    private final RepairAssignmentRepository repairAssignmentRepository;
    private final ClaimMapper claimMapper;
    private final Clock clock;

    @Transactional
    public ClaimResponse submitClaim(ClaimSubmitRequest request) {
        UserPrincipal principal = currentUserService.getCurrentPrincipal();
        Customer customer = customerService.getCurrentCustomerEntity();
        ProductRegistration registration = registrationService.findWithDetailsById(request.registrationId());

        if (!registration.getCustomer().getId().equals(customer.getId())) {
            throw new UnauthorizedActionException("You can only submit warranty claims for your own registered products.");
        }

        if (!warrantyCalculator.isUnderWarranty(registration.getWarrantyExpiryDate())) {
            throw new WarrantyExpiredException(
                    "Warranty expired on " + registration.getWarrantyExpiryDate()
                            + " for serial number " + registration.getSerialNumber() + "."
            );
        }

        if (claimRepository.existsByRegistrationIdAndStatusIn(registration.getId(), ClaimStatus.activeStatuses())) {
            throw new DuplicateResourceException(
                    "An active warranty claim already exists for serial number " + registration.getSerialNumber() + "."
            );
        }

        WarrantyClaim claim = WarrantyClaim.builder()
                .claimNumber(generateClaimNumber())
                .registration(registration)
                .customer(customer)
                .issueDescription(request.issueDescription().trim())
                .status(ClaimStatus.SUBMITTED)
                .build();

        WarrantyClaim saved = claimRepository.save(claim);
        ClaimHistory initialHistory = claimHistoryService.recordTransition(
                saved,
                null,
                ClaimStatus.SUBMITTED,
                principal,
                "Warranty claim submitted by customer."
        );

        notificationService.notify(
                customer.getUserAccount(),
                saved,
                "Warranty Claim Submitted",
                "Your claim " + saved.getClaimNumber() + " has been submitted for review.",
                NotificationType.CLAIM_SUBMITTED
        );

        log.info("Submitted claim {} for registration {}", saved.getClaimNumber(), registration.getId());
        return claimMapper.toResponse(saved, List.of(initialHistory));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ClaimResponse> listClaimsForCurrentUser(ClaimStatus status, Pageable pageable) {
        UserPrincipal principal = currentUserService.getCurrentPrincipal();
        Page<WarrantyClaim> page;
        if (principal.getRole() == UserRole.ADMIN) {
            page = status != null
                    ? claimRepository.findByStatus(status, pageable)
                    : claimRepository.findAll(pageable);
        } else if (principal.getRole() == UserRole.CUSTOMER) {
            Customer customer = customerService.getCurrentCustomerEntity();
            page = status != null
                    ? claimRepository.findByCustomerIdAndStatus(customer.getId(), status, pageable)
                    : claimRepository.findByCustomerId(customer.getId(), pageable);
        } else {
            throw new UnauthorizedActionException("Service centers must access assigned claims through the repair queue.");
        }
        return PagedResponse.from(page.map(claimMapper::toSummaryResponse));
    }

    @Transactional(readOnly = true)
    public ClaimResponse getClaim(UUID claimId) {
        WarrantyClaim claim = findWithDetailsById(claimId);
        enforceClaimReadAccess(claim);
        List<ClaimHistory> history = claimHistoryService.getHistoryForClaim(claimId);
        return claimMapper.toResponse(claim, history);
    }

    @Transactional(readOnly = true)
    public List<ClaimHistoryResponse> getClaimHistory(UUID claimId) {
        WarrantyClaim claim = findWithDetailsById(claimId);
        enforceClaimReadAccess(claim);
        return claimHistoryService.getHistoryForClaim(claimId).stream()
                .map(claimMapper::toHistoryResponse)
                .toList();
    }

    @Transactional
    public ClaimResponse approveClaim(UUID claimId, ClaimApproveRequest request) {
        UserPrincipal admin = currentUserService.getCurrentPrincipal();
        WarrantyClaim claim = findWithDetailsById(claimId);
        ClaimStatus previousStatus = claim.getStatus();

        if (!previousStatus.canTransitionTo(ClaimStatus.APPROVED)) {
            throw new InvalidStatusTransitionException(
                    "Cannot approve claim in status " + previousStatus + "."
            );
        }

        String remarks = request != null ? trimToNull(request.remarks()) : null;
        claim.setStatus(ClaimStatus.APPROVED);
        claim.setAdminRemarks(remarks);
        WarrantyClaim saved = claimRepository.save(claim);

        claimHistoryService.recordTransition(
                saved,
                previousStatus,
                ClaimStatus.APPROVED,
                admin,
                remarks != null ? remarks : "Claim approved by administrator."
        );

        notificationService.notify(
                saved.getCustomer().getUserAccount(),
                saved,
                "Warranty Claim Approved",
                "Your claim " + saved.getClaimNumber() + " has been approved and awaits service center assignment.",
                NotificationType.CLAIM_APPROVED
        );

        log.info("Admin {} approved claim {}", admin.getEmail(), saved.getClaimNumber());
        return claimMapper.toResponse(saved, claimHistoryService.getHistoryForClaim(claimId));
    }

    @Transactional
    public ClaimResponse rejectClaim(UUID claimId, ClaimRejectRequest request) {
        UserPrincipal admin = currentUserService.getCurrentPrincipal();
        WarrantyClaim claim = findWithDetailsById(claimId);
        ClaimStatus previousStatus = claim.getStatus();

        if (!previousStatus.canTransitionTo(ClaimStatus.REJECTED)) {
            throw new InvalidStatusTransitionException(
                    "Cannot reject claim in status " + previousStatus + "."
            );
        }

        String rejectionReason = request.rejectionReason().trim();
        String remarks = trimToNull(request.remarks());

        claim.setStatus(ClaimStatus.REJECTED);
        claim.setRejectionReason(rejectionReason);
        claim.setAdminRemarks(remarks);
        WarrantyClaim saved = claimRepository.save(claim);

        claimHistoryService.recordTransition(
                saved,
                previousStatus,
                ClaimStatus.REJECTED,
                admin,
                "Rejected: " + rejectionReason
        );

        notificationService.notify(
                saved.getCustomer().getUserAccount(),
                saved,
                "Warranty Claim Rejected",
                "Your claim " + saved.getClaimNumber() + " was rejected. Reason: " + rejectionReason,
                NotificationType.CLAIM_REJECTED
        );

        log.info("Admin {} rejected claim {}", admin.getEmail(), saved.getClaimNumber());
        return claimMapper.toResponse(saved, claimHistoryService.getHistoryForClaim(claimId));
    }

    @Transactional(readOnly = true)
    public WarrantyClaim findWithDetailsById(UUID claimId) {
        return claimRepository.findWithDetailsById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Warranty claim not found with id: " + claimId));
    }

    private void enforceClaimReadAccess(WarrantyClaim claim) {
        UserPrincipal principal = currentUserService.getCurrentPrincipal();
        if (principal.getRole() == UserRole.ADMIN) {
            return;
        }
        if (principal.getRole() == UserRole.CUSTOMER) {
            Customer customer = customerService.getCurrentCustomerEntity();
            if (claim.getCustomer().getId().equals(customer.getId())) {
                return;
            }
        }
        if (principal.getRole() == UserRole.SERVICE_CENTER) {
            ServiceCenter serviceCenter = serviceCenterRepository.findByUserAccountId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Service center profile not found for user."));
            RepairAssignment assignment = repairAssignmentRepository.findByClaimId(claim.getId()).orElse(null);
            if (assignment != null && assignment.getServiceCenter().getId().equals(serviceCenter.getId())) {
                return;
            }
        }
        throw new UnauthorizedActionException("You are not authorized to access this warranty claim.");
    }

    private String generateClaimNumber() {
        String datePart = CLAIM_DATE_FMT.format(clock.instant().atZone(clock.getZone()).toLocalDate());
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "CLM-" + datePart + "-" + suffix;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
