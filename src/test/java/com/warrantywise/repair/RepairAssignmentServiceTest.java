package com.warrantywise.repair;

import com.warrantywise.claim.ClaimHistoryService;
import com.warrantywise.claim.ClaimStatus;
import com.warrantywise.claim.WarrantyClaim;
import com.warrantywise.claim.WarrantyClaimRepository;
import com.warrantywise.claim.WarrantyClaimService;
import com.warrantywise.common.exception.InvalidStatusTransitionException;
import com.warrantywise.common.exception.UnauthorizedActionException;
import com.warrantywise.customer.Customer;
import com.warrantywise.notification.NotificationService;
import com.warrantywise.product.Product;
import com.warrantywise.registration.ProductRegistration;
import com.warrantywise.repair.dto.AssignClaimRequest;
import com.warrantywise.repair.dto.RepairAssignmentResponse;
import com.warrantywise.repair.dto.RepairStatusUpdateRequest;
import com.warrantywise.security.CurrentUserService;
import com.warrantywise.security.UserAccount;
import com.warrantywise.security.UserPrincipal;
import com.warrantywise.security.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepairAssignmentServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-02-05T12:00:00Z"), ZoneOffset.UTC);

    @Mock
    private RepairAssignmentRepository repairAssignmentRepository;
    @Mock
    private ServiceCenterRepository serviceCenterRepository;
    @Mock
    private ServiceCenterService serviceCenterService;
    @Mock
    private WarrantyClaimService warrantyClaimService;
    @Mock
    private WarrantyClaimRepository warrantyClaimRepository;
    @Mock
    private ClaimHistoryService claimHistoryService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private CurrentUserService currentUserService;

    private RepairAssignmentService repairAssignmentService;

    private WarrantyClaim approvedClaim;
    private ServiceCenter centerA;
    private ServiceCenter centerB;
    private UserPrincipal adminPrincipal;
    private UserPrincipal centerAPrincipal;
    private UserPrincipal centerBPrincipal;

    @BeforeEach
    void setUp() {
        repairAssignmentService = new RepairAssignmentService(
                repairAssignmentRepository,
                serviceCenterRepository,
                serviceCenterService,
                warrantyClaimService,
                warrantyClaimRepository,
                claimHistoryService,
                notificationService,
                currentUserService,
                new RepairAssignmentMapper(),
                FIXED_CLOCK
        );

        adminPrincipal = new UserPrincipal(UserAccount.builder()
                .id(UUID.randomUUID())
                .email("admin@warrantywise.com")
                .passwordHash("h")
                .fullName("Admin")
                .role(UserRole.ADMIN)
                .active(true)
                .build());

        UserAccount centerAAccount = UserAccount.builder()
                .id(UUID.randomUUID())
                .email("centera@warrantywise.com")
                .passwordHash("h")
                .fullName("Center A")
                .role(UserRole.SERVICE_CENTER)
                .active(true)
                .build();
        centerAPrincipal = new UserPrincipal(centerAAccount);
        centerA = ServiceCenter.builder()
                .id(UUID.randomUUID())
                .userAccount(centerAAccount)
                .code("SC-A")
                .name("Center A")
                .email("centera@warrantywise.com")
                .phone("111")
                .city("Bengaluru")
                .address("MG Road")
                .active(true)
                .build();

        UserAccount centerBAccount = UserAccount.builder()
                .id(UUID.randomUUID())
                .email("centerb@warrantywise.com")
                .passwordHash("h")
                .fullName("Center B")
                .role(UserRole.SERVICE_CENTER)
                .active(true)
                .build();
        centerBPrincipal = new UserPrincipal(centerBAccount);
        centerB = ServiceCenter.builder()
                .id(UUID.randomUUID())
                .userAccount(centerBAccount)
                .code("SC-B")
                .name("Center B")
                .email("centerb@warrantywise.com")
                .phone("222")
                .city("Pune")
                .address("FC Road")
                .active(true)
                .build();

        Customer customer = Customer.builder()
                .id(UUID.randomUUID())
                .userAccount(UserAccount.builder()
                        .id(UUID.randomUUID())
                        .email("cust@example.com")
                        .passwordHash("h")
                        .fullName("Customer")
                        .role(UserRole.CUSTOMER)
                        .active(true)
                        .build())
                .fullName("Customer")
                .email("cust@example.com")
                .build();

        Product product = Product.builder()
                .id(UUID.randomUUID())
                .sku("WW-1")
                .name("Laptop X")
                .build();

        ProductRegistration registration = ProductRegistration.builder()
                .id(UUID.randomUUID())
                .customer(customer)
                .product(product)
                .serialNumber("SN-X-01")
                .build();

        approvedClaim = WarrantyClaim.builder()
                .id(UUID.randomUUID())
                .claimNumber("CLM-20260205-111111")
                .registration(registration)
                .customer(customer)
                .issueDescription("Keyboard unresponsive")
                .status(ClaimStatus.APPROVED)
                .build();
    }

    @Test
    void assignClaim_shouldAssignApprovedClaimToActiveServiceCenter() {
        when(currentUserService.getCurrentPrincipal()).thenReturn(adminPrincipal);
        when(warrantyClaimService.findWithDetailsById(approvedClaim.getId())).thenReturn(approvedClaim);
        when(repairAssignmentRepository.existsByClaimId(approvedClaim.getId())).thenReturn(false);
        when(serviceCenterService.findWithUserById(centerA.getId())).thenReturn(centerA);
        when(warrantyClaimRepository.save(any(WarrantyClaim.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repairAssignmentRepository.save(any(RepairAssignment.class))).thenAnswer(inv -> {
            RepairAssignment ra = inv.getArgument(0);
            ra.setId(UUID.randomUUID());
            return ra;
        });

        RepairAssignmentResponse response = repairAssignmentService.assignClaim(
                approvedClaim.getId(),
                new AssignClaimRequest(centerA.getId(), "Urgent repair")
        );

        assertThat(response.status()).isEqualTo(RepairStatus.ASSIGNED);
        assertThat(response.claimStatus()).isEqualTo(ClaimStatus.ASSIGNED);
        assertThat(response.serviceCenterCode()).isEqualTo("SC-A");
    }

    @Test
    void assignClaim_shouldRejectNonApprovedClaim() {
        approvedClaim.setStatus(ClaimStatus.SUBMITTED);
        when(currentUserService.getCurrentPrincipal()).thenReturn(adminPrincipal);
        when(warrantyClaimService.findWithDetailsById(approvedClaim.getId())).thenReturn(approvedClaim);

        assertThatThrownBy(() -> repairAssignmentService.assignClaim(
                approvedClaim.getId(),
                new AssignClaimRequest(centerA.getId(), null)
        )).isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void updateRepairStatus_shouldEnforceOwnershipAndValidTransitions() {
        UUID assignmentId = UUID.randomUUID();
        approvedClaim.setStatus(ClaimStatus.ASSIGNED);
        RepairAssignment assignment = RepairAssignment.builder()
                .id(assignmentId)
                .claim(approvedClaim)
                .serviceCenter(centerA)
                .status(RepairStatus.ASSIGNED)
                .build();

        // Another service center must be blocked
        when(currentUserService.getCurrentPrincipal()).thenReturn(centerBPrincipal);
        when(serviceCenterRepository.findByUserAccountId(centerBPrincipal.getId())).thenReturn(Optional.of(centerB));
        when(repairAssignmentRepository.findWithDetailsById(assignmentId)).thenReturn(Optional.of(assignment));

        assertThatThrownBy(() -> repairAssignmentService.updateRepairStatus(
                assignmentId,
                new RepairStatusUpdateRequest(RepairStatus.IN_REPAIR, "Starting")
        )).isInstanceOf(UnauthorizedActionException.class);

        // Skipping IN_REPAIR must fail
        when(currentUserService.getCurrentPrincipal()).thenReturn(centerAPrincipal);
        when(serviceCenterRepository.findByUserAccountId(centerAPrincipal.getId())).thenReturn(Optional.of(centerA));

        assertThatThrownBy(() -> repairAssignmentService.updateRepairStatus(
                assignmentId,
                new RepairStatusUpdateRequest(RepairStatus.REPAIRED, "Skipping step")
        )).isInstanceOf(InvalidStatusTransitionException.class);

        // Valid lifecycle: ASSIGNED -> IN_REPAIR -> REPAIRED -> CLOSED
        when(repairAssignmentRepository.save(any(RepairAssignment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(warrantyClaimRepository.save(any(WarrantyClaim.class))).thenAnswer(inv -> inv.getArgument(0));

        RepairAssignmentResponse inRepair = repairAssignmentService.updateRepairStatus(
                assignmentId,
                new RepairStatusUpdateRequest(RepairStatus.IN_REPAIR, "Diagnostics started")
        );
        assertThat(inRepair.status()).isEqualTo(RepairStatus.IN_REPAIR);
        assertThat(inRepair.startedAt()).isNotNull();

        RepairAssignmentResponse repaired = repairAssignmentService.updateRepairStatus(
                assignmentId,
                new RepairStatusUpdateRequest(RepairStatus.REPAIRED, "Keyboard replaced")
        );
        assertThat(repaired.status()).isEqualTo(RepairStatus.REPAIRED);
        assertThat(repaired.repairedAt()).isNotNull();

        RepairAssignmentResponse closed = repairAssignmentService.updateRepairStatus(
                assignmentId,
                new RepairStatusUpdateRequest(RepairStatus.CLOSED, "Delivered to customer")
        );
        assertThat(closed.status()).isEqualTo(RepairStatus.CLOSED);
        assertThat(closed.claimStatus()).isEqualTo(ClaimStatus.CLOSED);
        assertThat(closed.completedAt()).isNotNull();
    }
}
