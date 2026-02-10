package com.warrantywise.notification.dto;

import com.warrantywise.notification.NotificationType;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * API representation of a user notification.
 */
public record NotificationResponse(
        UUID id,
        UUID claimId,
        String title,
        String message,
        NotificationType type,
        boolean read,
        OffsetDateTime createdAt
) {
}
