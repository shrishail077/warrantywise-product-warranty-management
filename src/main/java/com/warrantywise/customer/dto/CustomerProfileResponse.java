package com.warrantywise.customer.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Public API representation of a customer profile.
 */
public record CustomerProfileResponse(
        UUID id,
        UUID userId,
        String fullName,
        String email,
        String phone,
        String address,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
