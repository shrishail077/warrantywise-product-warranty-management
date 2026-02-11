package com.warrantywise.repair.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Request payload for assigning an approved claim to a service center.
 */
public record AssignClaimRequest(
        @Schema(description = "Target service center ID", example = "33333333-3333-3333-3333-333333333333")
        @NotNull(message = "Service center ID is required")
        UUID serviceCenterId,

        @Schema(description = "Optional assignment notes for technicians", example = "Prioritize screen panel diagnostic within 48 hours.")
        @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
        String remarks
) {
}
