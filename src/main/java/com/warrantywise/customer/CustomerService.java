package com.warrantywise.customer;

import com.warrantywise.common.exception.ResourceNotFoundException;
import com.warrantywise.customer.dto.CustomerProfileResponse;
import com.warrantywise.customer.dto.CustomerProfileUpdateRequest;
import com.warrantywise.security.CurrentUserService;
import com.warrantywise.security.UserAccount;
import com.warrantywise.security.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

/**
 * Resolves and updates customer profiles linked to authenticated customer accounts.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUserService currentUserService;
    private final CustomerMapper customerMapper;

    @Transactional(readOnly = true)
    public CustomerProfileResponse getCurrentCustomerProfile() {
        Customer customer = getCurrentCustomerEntity();
        return customerMapper.toResponse(customer);
    }

    @Transactional
    public CustomerProfileResponse updateCurrentCustomerProfile(CustomerProfileUpdateRequest request) {
        Customer customer = getCurrentCustomerEntity();
        String trimmedName = request.fullName().trim();

        customer.setFullName(trimmedName);
        customer.setPhone(trimToNull(request.phone()));
        customer.setAddress(trimToNull(request.address()));

        UserAccount userAccount = customer.getUserAccount();
        userAccount.setFullName(trimmedName);
        userAccountRepository.save(userAccount);

        Customer updated = customerRepository.save(customer);
        log.info("Updated profile for customer {}", updated.getId());
        return customerMapper.toResponse(updated);
    }

    @Transactional(readOnly = true)
    public Customer getCurrentCustomerEntity() {
        UUID userId = currentUserService.getCurrentPrincipal().getId();
        return customerRepository.findByUserAccountId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found for authenticated user."));
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
