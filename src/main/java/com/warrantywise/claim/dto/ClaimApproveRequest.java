package com.warrantywise.claim.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * Request payload for admin approval of a submitted warranty claim.
 */
public record ClaimApproveRequest(
        @Schema(description = "Optional administrative review remarks", example = "Verified purchase invoice and reported display defect under coverage.")
        @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
        String remarks
) {
}
