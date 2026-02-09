package com.warrantywise.registration;

import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.common.exception.BusinessRuleException;
import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.common.exception.ResourceNotFoundException;
import com.warrantywise.common.exception.UnauthorizedActionException;
import com.warrantywise.customer.Customer;
import com.warrantywise.customer.CustomerService;
import com.warrantywise.product.Product;
import com.warrantywise.product.ProductService;
import com.warrantywise.registration.dto.ProductRegistrationRequest;
import com.warrantywise.registration.dto.ProductRegistrationResponse;
import com.warrantywise.registration.dto.WarrantyStatusResponse;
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

import java.time.LocalDate;
import java.util.UUID;

/**
 * Handles customer product registration, duplicate serial enforcement, and warranty checks.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductRegistrationService {

    private final ProductRegistrationRepository registrationRepository;
    private final CustomerService customerService;
    private final ProductService productService;
    private final CurrentUserService currentUserService;
    private final WarrantyCalculator warrantyCalculator;
    private final ProductRegistrationMapper registrationMapper;

    @Transactional
    public ProductRegistrationResponse registerProduct(ProductRegistrationRequest request) {
        Customer customer = customerService.getCurrentCustomerEntity();
        Product product = productService.findEntityById(request.productId());
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new BusinessRuleException("Inactive products cannot be registered.");
        }

        warrantyCalculator.validatePurchaseDate(request.purchaseDate());

        String normalizedSerial = normalizeSerialNumber(request.serialNumber());
        if (registrationRepository.existsBySerialNumberIgnoreCase(normalizedSerial)) {
            throw new DuplicateResourceException("Serial number '" + normalizedSerial + "' is already registered.");
        }

        LocalDate warrantyStart = request.purchaseDate();
        LocalDate warrantyExpiry = warrantyCalculator.calculateExpiryDate(
                warrantyStart,
                product.getWarrantyDurationMonths()
        );

        ProductRegistration registration = ProductRegistration.builder()
                .customer(customer)
                .product(product)
                .serialNumber(normalizedSerial)
                .purchaseDate(request.purchaseDate())
                .warrantyStartDate(warrantyStart)
                .warrantyExpiryDate(warrantyExpiry)
                .invoiceNumber(trimToNull(request.invoiceNumber()))
                .build();

        ProductRegistration saved = registrationRepository.save(registration);
        log.info("Registered serial {} for customer {} (expires {})", normalizedSerial, customer.getId(), warrantyExpiry);
        return registrationMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductRegistrationResponse> listRegistrations(Pageable pageable) {
        UserPrincipal principal = currentUserService.getCurrentPrincipal();
        Page<ProductRegistration> page;
        if (principal.getRole() == UserRole.ADMIN) {
            page = registrationRepository.findAll(pageable);
        } else {
            Customer customer = customerService.getCurrentCustomerEntity();
            page = registrationRepository.findByCustomerId(customer.getId(), pageable);
        }
        return PagedResponse.from(page.map(registrationMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public ProductRegistrationResponse getRegistration(UUID registrationId) {
        ProductRegistration registration = findWithDetailsById(registrationId);
        enforceRegistrationReadAccess(registration);
        return registrationMapper.toResponse(registration);
    }

    @Transactional(readOnly = true)
    public WarrantyStatusResponse checkWarrantyBySerialNumber(String serialNumber) {
        if (!StringUtils.hasText(serialNumber)) {
            throw new BusinessRuleException("Serial number must not be blank.");
        }
        String normalizedSerial = normalizeSerialNumber(serialNumber);
        ProductRegistration registration = registrationRepository.findWithDetailsBySerialNumberIgnoreCase(normalizedSerial)
                .orElseThrow(() -> new ResourceNotFoundException("No registration found for serial number: " + normalizedSerial));
        enforceRegistrationReadAccess(registration);
        return registrationMapper.toWarrantyStatusResponse(registration);
    }

    @Transactional(readOnly = true)
    public WarrantyStatusResponse checkWarrantyByRegistrationId(UUID registrationId) {
        ProductRegistration registration = findWithDetailsById(registrationId);
        enforceRegistrationReadAccess(registration);
        return registrationMapper.toWarrantyStatusResponse(registration);
    }

    @Transactional(readOnly = true)
    public ProductRegistration findWithDetailsById(UUID registrationId) {
        return registrationRepository.findWithDetailsById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Product registration not found with id: " + registrationId));
    }

    private void enforceRegistrationReadAccess(ProductRegistration registration) {
        UserPrincipal principal = currentUserService.getCurrentPrincipal();
        if (principal.getRole() == UserRole.ADMIN) {
            return;
        }
        if (principal.getRole() == UserRole.CUSTOMER) {
            Customer customer = customerService.getCurrentCustomerEntity();
            if (registration.getCustomer().getId().equals(customer.getId())) {
                return;
            }
        }
        throw new UnauthorizedActionException("You are not authorized to access this product registration.");
    }

    private String normalizeSerialNumber(String serialNumber) {
        return serialNumber.trim().toUpperCase();
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
