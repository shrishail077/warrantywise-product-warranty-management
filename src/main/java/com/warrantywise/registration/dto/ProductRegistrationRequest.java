package com.warrantywise.registration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Request payload for registering a purchased product against a customer account.
 */
public record ProductRegistrationRequest(
        @Schema(description = "Catalog product identifier", example = "11111111-1111-1111-1111-111111111111")
        @NotNull(message = "Product ID is required")
        UUID productId,

        @Schema(description = "Unique hardware serial number", example = "SN-APX-2026-0001")
        @NotBlank(message = "Serial number is required")
        @Size(max = 100, message = "Serial number must not exceed 100 characters")
        String serialNumber,

        @Schema(description = "Date of purchase (cannot be in the future)", example = "2026-01-15")
        @NotNull(message = "Purchase date is required")
        LocalDate purchaseDate,

        @Schema(description = "Optional retail invoice reference", example = "INV-2026-8841")
        @Size(max = 100, message = "Invoice number must not exceed 100 characters")
        String invoiceNumber
) {
}
