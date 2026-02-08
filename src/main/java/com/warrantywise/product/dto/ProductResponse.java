package com.warrantywise.product.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Public API representation of a catalog product.
 */
public record ProductResponse(
        UUID id,
        String sku,
        String name,
        String category,
        String brand,
        String description,
        Integer warrantyDurationMonths,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
