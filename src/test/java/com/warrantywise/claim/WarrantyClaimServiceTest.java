package com.warrantywise.claim;

import com.warrantywise.claim.dto.ClaimApproveRequest;
import com.warrantywise.claim.dto.ClaimRejectRequest;
import com.warrantywise.claim.dto.ClaimResponse;
import com.warrantywise.claim.dto.ClaimSubmitRequest;
import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.common.exception.InvalidStatusTransitionException;
import com.warrantywise.common.exception.UnauthorizedActionException;
import com.warrantywise.common.exception.WarrantyExpiredException;
import com.warrantywise.customer.Customer;
import com.warrantywise.customer.CustomerService;
import com.warrantywise.notification.NotificationService;
import com.warrantywise.product.Product;
import com.warrantywise.registration.ProductRegistration;
import com.warrantywise.registration.ProductRegistrationService;
import com.warrantywise.registration.WarrantyCalculator;
import com.warrantywise.repair.RepairAssignmentRepository;
import com.warrantywise.repair.ServiceCenterRepository;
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
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WarrantyClaimServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-02-05T10:00:00Z"), ZoneOffset.UTC);

    @Mock
    private WarrantyClaimRepository claimRepository;
    @Mock
    private ProductRegistrationService registrationService;
    @Mock
    private CustomerService customerService;
    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private ClaimHistoryService claimHistoryService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private ServiceCenterRepository serviceCenterRepository;
    @Mock
    private RepairAssignmentRepository repairAssignmentRepository;

    private WarrantyClaimService claimService;

    private Customer owner;
    private Customer otherCustomer;
    private UserPrincipal ownerPrincipal;
    private UserPrincipal adminPrincipal;
    private ProductRegistration activeRegistration;

    @BeforeEach
    void setUp() {
        WarrantyCalculator calculator = new WarrantyCalculator(FIXED_CLOCK);
        claimService = new WarrantyClaimService(
                claimRepository,
                registrationService,
                customerService,
                currentUserService,
                calculator,
                claimHistoryService,
                notificationService,
                serviceCenterRepository,
                repairAssignmentRepository,
                new ClaimMapper(),
                FIXED_CLOCK
        );

        UserAccount ownerAccount = UserAccount.builder()
                .id(UUID.randomUUID())
                .email("owner@example.com")
                .passwordHash("h")
                .fullName("Owner User")
                .role(UserRole.CUSTOMER)
                .active(true)
                .build();
        owner = Customer.builder()
                .id(UUID.randomUUID())
                .userAccount(ownerAccount)
                .fullName("Owner User")
                .email("owner@example.com")
                .build();
        ownerPrincipal = new UserPrincipal(ownerAccount);

        UserAccount otherAccount = UserAccount.builder()
                .id(UUID.randomUUID())
                .email("other@example.com")
                .passwordHash("h")
                .fullName("Other User")
                .role(UserRole.CUSTOMER)
                .active(true)
                .build();
        otherCustomer = Customer.builder()
                .id(UUID.randomUUID())
                .userAccount(otherAccount)
                .fullName("Other User")
                .email("other@example.com")
                .build();

        adminPrincipal = new UserPrincipal(UserAccount.builder()
                .id(UUID.randomUUID())
                .email("admin@warrantywise.com")
                .passwordHash("h")
                .fullName("Admin")
                .role(UserRole.ADMIN)
                .active(true)
                .build());

        Product product = Product.builder()
                .id(UUID.randomUUID())
                .sku("WW-MON-27")
                .name("UltraSharp 27")
                .category("Monitors")
                .brand("ApexTech")
                .warrantyDurationMonths(24)
                .active(true)
                .build();

        activeRegistration = ProductRegistration.builder()
                .id(UUID.randomUUID())
                .customer(owner)
                .product(product)
                .serialNumber("SN-MON-001")
                .purchaseDate(LocalDate.of(2025, 8, 1))
                .warrantyStartDate(LocalDate.of(2025, 8, 1))
                .warrantyExpiryDate(LocalDate.of(2027, 8, 1))
                .build();
    }

    @Test
    void submitClaim_shouldCreateClaimAndRecordInitialHistory() {
        ClaimSubmitRequest request = new ClaimSubmitRequest(
                activeRegistration.getId(),
                "Screen shows vertical lines after startup."
        );

        when(currentUserService.getCurrentPrincipal()).thenReturn(ownerPrincipal);
        when(customerService.getCurrentCustomerEntity()).thenReturn(owner);
        when(registrationService.findWithDetailsById(activeRegistration.getId())).thenReturn(activeRegistration);
        when(claimRepository.existsByRegistrationIdAndStatusIn(eq(activeRegistration.getId()), any())).thenReturn(false);
        when(claimRepository.save(any(WarrantyClaim.class))).thenAnswer(inv -> {
            WarrantyClaim c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });
        when(claimHistoryService.recordTransition(any(), any(), any(), any(), any())).thenAnswer(inv ->
                ClaimHistory.builder()
                        .id(UUID.randomUUID())
                        .claim(inv.getArgument(0))
                        .previousStatus(inv.getArgument(1))
                        .newStatus(inv.getArgument(2))
                        .changedBy(ownerPrincipal.getEmail())
                        .changedByRole("CUSTOMER")
                        .remarks(inv.getArgument(4))
                        .changedAt(OffsetDateTime.now(FIXED_CLOCK))
                        .build());

        ClaimResponse response = claimService.submitClaim(request);

        assertThat(response.status()).isEqualTo(ClaimStatus.SUBMITTED);
        assertThat(response.claimNumber()).startsWith("CLM-20260205-");
        assertThat(response.history()).hasSize(1);
        verify(notificationService).notify(eq(owner.getUserAccount()), any(), any(), any(), any());
    }

    @Test
    void submitClaim_shouldRejectNonOwner() {
        when(currentUserService.getCurrentPrincipal()).thenReturn(new UserPrincipal(otherCustomer.getUserAccount()));
        when(customerService.getCurrentCustomerEntity()).thenReturn(otherCustomer);
        when(registrationService.findWithDetailsById(activeRegistration.getId())).thenReturn(activeRegistration);

        assertThatThrownBy(() -> claimService.submitClaim(new ClaimSubmitRequest(
                activeRegistration.getId(),
                "Trying to claim another person's device."
        ))).isInstanceOf(UnauthorizedActionException.class);
    }

    @Test
    void submitClaim_shouldRejectExpiredWarranty() {
        activeRegistration.setWarrantyExpiryDate(LocalDate.of(2026, 2, 4));
        when(currentUserService.getCurrentPrincipal()).thenReturn(ownerPrincipal);
        when(customerService.getCurrentCustomerEntity()).thenReturn(owner);
        when(registrationService.findWithDetailsById(activeRegistration.getId())).thenReturn(activeRegistration);

        assertThatThrownBy(() -> claimService.submitClaim(new ClaimSubmitRequest(
                activeRegistration.getId(),
                "Device stopped powering on yesterday."
        ))).isInstanceOf(WarrantyExpiredException.class);
    }

    @Test
    void submitClaim_shouldRejectDuplicateOpenClaim() {
        when(currentUserService.getCurrentPrincipal()).thenReturn(ownerPrincipal);
        when(customerService.getCurrentCustomerEntity()).thenReturn(owner);
        when(registrationService.findWithDetailsById(activeRegistration.getId())).thenReturn(activeRegistration);
        when(claimRepository.existsByRegistrationIdAndStatusIn(eq(activeRegistration.getId()), any())).thenReturn(true);

        assertThatThrownBy(() -> claimService.submitClaim(new ClaimSubmitRequest(
                activeRegistration.getId(),
                "Duplicate claim for same active registration."
        ))).isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void approveAndRejectClaim_shouldEnforceTransitions() {
        UUID claimId = UUID.randomUUID();
        WarrantyClaim claim = WarrantyClaim.builder()
                .id(claimId)
                .claimNumber("CLM-20260205-ABC123")
                .registration(activeRegistration)
                .customer(owner)
                .issueDescription("Backlight failure")
                .status(ClaimStatus.SUBMITTED)
                .build();

        when(currentUserService.getCurrentPrincipal()).thenReturn(adminPrincipal);
        when(claimRepository.findWithDetailsById(claimId)).thenReturn(Optional.of(claim));
        when(claimRepository.save(any(WarrantyClaim.class))).thenAnswer(inv -> inv.getArgument(0));
        when(claimHistoryService.getHistoryForClaim(claimId)).thenReturn(List.of());

        ClaimResponse approved = claimService.approveClaim(claimId, new ClaimApproveRequest("Approved for repair"));
        assertThat(approved.status()).isEqualTo(ClaimStatus.APPROVED);

        assertThatThrownBy(() -> claimService.rejectClaim(claimId, new ClaimRejectRequest("Too late", null)))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }
}
