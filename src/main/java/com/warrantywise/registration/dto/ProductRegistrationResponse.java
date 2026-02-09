package com.warrantywise.registration.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * API response representing a customer's registered product and computed warranty window.
 */
public record ProductRegistrationResponse(
        UUID id,
        UUID customerId,
        String customerName,
        UUID productId,
        String productSku,
        String productName,
        String brand,
        String serialNumber,
        LocalDate purchaseDate,
        LocalDate warrantyStartDate,
        LocalDate warrantyExpiryDate,
        Integer warrantyDurationMonths,
        boolean underWarranty,
        long remainingWarrantyDays,
        String invoiceNumber,
        OffsetDateTime createdAt
) {
}
