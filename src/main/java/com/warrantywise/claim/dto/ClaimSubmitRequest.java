package com.warrantywise.claim.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Request payload for a customer submitting a warranty repair claim.
 */
public record ClaimSubmitRequest(
        @Schema(description = "ID of the customer's registered product", example = "22222222-2222-2222-2222-222222222222")
        @NotNull(message = "Registration ID is required")
        UUID registrationId,

        @Schema(description = "Detailed description of the hardware or software defect", example = "Display backlight flickers intermittently after 20 minutes of operation")
        @NotBlank(message = "Issue description is required")
        @Size(min = 10, max = 2000, message = "Issue description must be between 10 and 2000 characters")
        String issueDescription
) {
}
