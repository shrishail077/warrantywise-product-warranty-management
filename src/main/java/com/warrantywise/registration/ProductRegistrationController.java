package com.warrantywise.registration;

import com.warrantywise.common.dto.ApiResponse;
import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.registration.dto.ProductRegistrationRequest;
import com.warrantywise.registration.dto.ProductRegistrationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Endpoints for registering purchased products and viewing customer registrations.
 */
@RestController
@RequestMapping("/api/registrations")
@RequiredArgsConstructor
@Tag(name = "Product Registrations", description = "Register purchased products and inspect warranty coverage")
public class ProductRegistrationController {

    private final ProductRegistrationService registrationService;

    @PostMapping
    @Operation(summary = "Register a purchased product using serial number and purchase date")
    public ResponseEntity<ApiResponse<ProductRegistrationResponse>> registerProduct(
            @Valid @RequestBody ProductRegistrationRequest request
    ) {
        ProductRegistrationResponse response = registrationService.registerProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Product registered successfully", response));
    }

    @GetMapping
    @Operation(summary = "List product registrations (customer sees own, admin sees all)")
    public ResponseEntity<ApiResponse<PagedResponse<ProductRegistrationResponse>>> listRegistrations(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok(registrationService.listRegistrations(pageable)));
    }

    @GetMapping("/{registrationId}")
    @Operation(summary = "Get a product registration by ID")
    public ResponseEntity<ApiResponse<ProductRegistrationResponse>> getRegistration(@PathVariable UUID registrationId) {
        return ResponseEntity.ok(ApiResponse.ok(registrationService.getRegistration(registrationId)));
    }
}
