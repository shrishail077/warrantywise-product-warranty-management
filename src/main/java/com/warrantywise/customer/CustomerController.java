package com.warrantywise.customer;

import com.warrantywise.common.dto.ApiResponse;
import com.warrantywise.customer.dto.CustomerProfileResponse;
import com.warrantywise.customer.dto.CustomerProfileUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer self-service profile endpoints.
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "Manage authenticated customer profile")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated customer profile")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> getMyProfile() {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getCurrentCustomerProfile()));
    }

    @PutMapping("/me")
    @Operation(summary = "Update current authenticated customer profile")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> updateMyProfile(
            @Valid @RequestBody CustomerProfileUpdateRequest request
    ) {
        CustomerProfileResponse updated = customerService.updateCurrentCustomerProfile(request);
        return ResponseEntity.ok(ApiResponse.ok("Customer profile updated successfully", updated));
    }
}
