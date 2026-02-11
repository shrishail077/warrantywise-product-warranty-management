package com.warrantywise.repair.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating an authorized service center and its login account.
 */
public record ServiceCenterCreateRequest(
        @Schema(description = "Unique service center code", example = "SC-BLR-01")
        @NotBlank(message = "Service center code is required")
        @Size(max = 50, message = "Code must not exceed 50 characters")
        String code,

        @Schema(description = "Service center name", example = "Bengaluru Authorized Repair Hub")
        @NotBlank(message = "Service center name is required")
        @Size(max = 150, message = "Name must not exceed 150 characters")
        String name,

        @Schema(description = "Login and contact email address", example = "blr.repairs@warrantywise.com")
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 150, message = "Email must not exceed 150 characters")
        String email,

        @Schema(description = "Initial password for service center login", example = "Service@12345")
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        String password,

        @Schema(description = "Contact phone number", example = "+91-80-40001122")
        @NotBlank(message = "Phone number is required")
        @Size(max = 30, message = "Phone must not exceed 30 characters")
        String phone,

        @Schema(description = "City location", example = "Bengaluru")
        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City must not exceed 100 characters")
        String city,

        @Schema(description = "Street address", example = "45 Indiranagar 100 Feet Road, Bengaluru")
        @NotBlank(message = "Address is required")
        @Size(max = 500, message = "Address must not exceed 500 characters")
        String address
) {
}
