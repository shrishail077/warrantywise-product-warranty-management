package com.warrantywise.repair.dto;

import com.warrantywise.repair.RepairStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for a service center updating repair execution status.
 */
public record RepairStatusUpdateRequest(
        @Schema(description = "Target repair status (IN_REPAIR, REPAIRED, or CLOSED)", example = "IN_REPAIR")
        @NotNull(message = "Target repair status is required")
        RepairStatus status,

        @Schema(description = "Diagnostic or completion remarks", example = "Replaced defective display panel and verified power cycling.")
        @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
        String remarks
) {
}
