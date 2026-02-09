package com.warrantywise.registration.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * API response summarizing warranty eligibility for a registered serial number.
 */
public record WarrantyStatusResponse(
        UUID registrationId,
        String serialNumber,
        UUID productId,
        String productName,
        LocalDate purchaseDate,
        LocalDate warrantyStartDate,
        LocalDate warrantyExpiryDate,
        boolean underWarranty,
        long remainingDays,
        String statusMessage
) {
}
