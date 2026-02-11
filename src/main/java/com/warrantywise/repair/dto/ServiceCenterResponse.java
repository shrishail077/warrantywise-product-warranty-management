package com.warrantywise.repair.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Public API representation of an authorized service center.
 */
public record ServiceCenterResponse(
        UUID id,
        UUID userId,
        String code,
        String name,
        String email,
        String phone,
        String city,
        String address,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
