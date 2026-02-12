package com.warrantywise.notification;

import com.warrantywise.notification.dto.NotificationResponse;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Maps {@link Notification} entities to API response DTOs.
 */
@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification notification) {
        UUID claimId = notification.getClaim() != null ? notification.getClaim().getId() : null;
        return new NotificationResponse(
                notification.getId(),
                claimId,
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                Boolean.TRUE.equals(notification.getRead()),
                notification.getCreatedAt()
        );
    }
}
