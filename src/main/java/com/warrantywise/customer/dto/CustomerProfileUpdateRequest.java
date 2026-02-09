package com.warrantywise.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating the authenticated customer's profile details.
 */
public record CustomerProfileUpdateRequest(
        @Schema(description = "Customer full name", example = "Aarav Sharma")
        @NotBlank(message = "Full name is required")
        @Size(max = 150, message = "Full name must not exceed 150 characters")
        String fullName,

        @Schema(description = "Contact phone number", example = "+91-9876543210")
        @Size(max = 30, message = "Phone must not exceed 30 characters")
        String phone,

        @Schema(description = "Mailing address", example = "221B MG Road, Bengaluru, KA 560001")
        @Size(max = 500, message = "Address must not exceed 500 characters")
        String address
) {
}
