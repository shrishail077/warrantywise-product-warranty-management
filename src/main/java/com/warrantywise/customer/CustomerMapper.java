package com.warrantywise.customer;

import com.warrantywise.customer.dto.CustomerProfileResponse;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Customer} entities to response DTOs.
 */
@Component
public class CustomerMapper {

    public CustomerProfileResponse toResponse(Customer customer) {
        return new CustomerProfileResponse(
                customer.getId(),
                customer.getUserAccount().getId(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getAddress(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}
