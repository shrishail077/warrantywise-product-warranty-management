package com.warrantywise.claim.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for admin rejection of a submitted warranty claim.
 */
public record ClaimRejectRequest(
        @Schema(description = "Reason for rejecting the warranty claim", example = "Physical liquid damage is excluded from standard manufacturer warranty.")
        @NotBlank(message = "Rejection reason is required")
        @Size(min = 5, max = 1000, message = "Rejection reason must be between 5 and 1000 characters")
        String rejectionReason,

        @Schema(description = "Optional internal review remarks", example = "Reviewed attached inspection notes.")
        @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
        String remarks
) {
}
