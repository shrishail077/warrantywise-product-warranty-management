package com.warrantywise.registration;

import com.warrantywise.common.exception.BusinessRuleException;
import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.common.exception.UnauthorizedActionException;
import com.warrantywise.customer.Customer;
import com.warrantywise.customer.CustomerService;
import com.warrantywise.product.Product;
import com.warrantywise.product.ProductService;
import com.warrantywise.registration.dto.ProductRegistrationRequest;
import com.warrantywise.registration.dto.ProductRegistrationResponse;
import com.warrantywise.registration.dto.WarrantyStatusResponse;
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
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductRegistrationServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-02-05T10:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ProductRegistrationRepository registrationRepository;
    @Mock
    private CustomerService customerService;
    @Mock
    private ProductService productService;
    @Mock
    private CurrentUserService currentUserService;

    private WarrantyCalculator warrantyCalculator;
    private ProductRegistrationService registrationService;

    private Customer customer;
    private Product activeProduct;

    @BeforeEach
    void setUp() {
        warrantyCalculator = new WarrantyCalculator(FIXED_CLOCK);
        ProductRegistrationMapper mapper = new ProductRegistrationMapper(warrantyCalculator);
        registrationService = new ProductRegistrationService(
                registrationRepository,
                customerService,
                productService,
                currentUserService,
                warrantyCalculator,
                mapper
        );

        UserAccount userAccount = UserAccount.builder()
                .id(UUID.randomUUID())
                .email("customer@example.com")
                .passwordHash("hash")
                .fullName("Priya Nair")
                .role(UserRole.CUSTOMER)
                .active(true)
                .build();
        customer = Customer.builder()
                .id(UUID.randomUUID())
                .userAccount(userAccount)
                .fullName("Priya Nair")
                .email("customer@example.com")
                .build();

        activeProduct = Product.builder()
                .id(UUID.randomUUID())
                .sku("WW-TV-55")
                .name("Vision 55 OLED")
                .category("Televisions")
                .brand("ApexTech")
                .warrantyDurationMonths(24)
                .active(true)
                .build();
    }

    @Test
    void registerProduct_shouldCalculateWarrantyExpiryAutomatically() {
        LocalDate purchaseDate = LocalDate.of(2025, 6, 15);
        ProductRegistrationRequest request = new ProductRegistrationRequest(
                activeProduct.getId(),
                " sn-tv-2025-999 ",
                purchaseDate,
                "INV-991"
        );

        when(customerService.getCurrentCustomerEntity()).thenReturn(customer);
        when(productService.findEntityById(activeProduct.getId())).thenReturn(activeProduct);
        when(registrationRepository.existsBySerialNumberIgnoreCase("SN-TV-2025-999")).thenReturn(false);
        when(registrationRepository.save(any(ProductRegistration.class))).thenAnswer(inv -> {
            ProductRegistration reg = inv.getArgument(0);
            reg.setId(UUID.randomUUID());
            return reg;
        });

        ProductRegistrationResponse response = registrationService.registerProduct(request);

        assertThat(response.serialNumber()).isEqualTo("SN-TV-2025-999");
        assertThat(response.warrantyStartDate()).isEqualTo(LocalDate.of(2025, 6, 15));
        assertThat(response.warrantyExpiryDate()).isEqualTo(LocalDate.of(2027, 6, 15));
        assertThat(response.underWarranty()).isTrue();
    }

    @Test
    void registerProduct_shouldRejectFuturePurchaseDate() {
        LocalDate futureDate = LocalDate.of(2026, 2, 6);
        ProductRegistrationRequest request = new ProductRegistrationRequest(
                activeProduct.getId(),
                "SN-FUTURE-01",
                futureDate,
                null
        );

        when(customerService.getCurrentCustomerEntity()).thenReturn(customer);
        when(productService.findEntityById(activeProduct.getId())).thenReturn(activeProduct);

        assertThatThrownBy(() -> registrationService.registerProduct(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("future");
    }

    @Test
    void registerProduct_shouldRejectDuplicateSerialNumber() {
        ProductRegistrationRequest request = new ProductRegistrationRequest(
                activeProduct.getId(),
                "SN-DUP-01",
                LocalDate.of(2026, 1, 10),
                null
        );

        when(customerService.getCurrentCustomerEntity()).thenReturn(customer);
        when(productService.findEntityById(activeProduct.getId())).thenReturn(activeProduct);
        when(registrationRepository.existsBySerialNumberIgnoreCase("SN-DUP-01")).thenReturn(true);

        assertThatThrownBy(() -> registrationService.registerProduct(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("SN-DUP-01");
    }

    @Test
    void checkWarrantyBySerialNumber_shouldReportExpiredAndRejectUnauthorizedCustomer() {
        ProductRegistration expiredRegistration = ProductRegistration.builder()
                .id(UUID.randomUUID())
                .customer(customer)
                .product(activeProduct)
                .serialNumber("SN-EXP-01")
                .purchaseDate(LocalDate.of(2023, 1, 1))
                .warrantyStartDate(LocalDate.of(2023, 1, 1))
                .warrantyExpiryDate(LocalDate.of(2025, 1, 1))
                .build();

        when(registrationRepository.findWithDetailsBySerialNumberIgnoreCase("SN-EXP-01"))
                .thenReturn(Optional.of(expiredRegistration));
        when(currentUserService.getCurrentPrincipal()).thenReturn(new UserPrincipal(customer.getUserAccount()));
        when(customerService.getCurrentCustomerEntity()).thenReturn(customer);

        WarrantyStatusResponse status = registrationService.checkWarrantyBySerialNumber("sn-exp-01");
        assertThat(status.underWarranty()).isFalse();
        assertThat(status.remainingDays()).isZero();

        Customer otherCustomer = Customer.builder()
                .id(UUID.randomUUID())
                .userAccount(UserAccount.builder()
                        .id(UUID.randomUUID())
                        .email("other@example.com")
                        .passwordHash("h")
                        .fullName("Other")
                        .role(UserRole.CUSTOMER)
                        .active(true)
                        .build())
                .build();
        when(currentUserService.getCurrentPrincipal()).thenReturn(new UserPrincipal(otherCustomer.getUserAccount()));
        when(customerService.getCurrentCustomerEntity()).thenReturn(otherCustomer);

        assertThatThrownBy(() -> registrationService.checkWarrantyBySerialNumber("SN-EXP-01"))
                .isInstanceOf(UnauthorizedActionException.class);
    }
}
