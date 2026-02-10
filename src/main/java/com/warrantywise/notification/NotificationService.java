package com.warrantywise.notification;

import com.warrantywise.claim.WarrantyClaim;
import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.common.exception.ResourceNotFoundException;
import com.warrantywise.notification.dto.NotificationResponse;
import com.warrantywise.security.CurrentUserService;
import com.warrantywise.security.UserAccount;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Manages persisted user notifications for claim and repair lifecycle events.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;
    private final NotificationMapper notificationMapper;

    @Transactional
    public void notify(
            UserAccount recipient,
            WarrantyClaim claim,
            String title,
            String message,
            NotificationType type
    ) {
        if (recipient == null) {
            return;
        }
        Notification notification = Notification.builder()
                .recipient(recipient)
                .claim(claim)
                .title(title)
                .message(message)
                .type(type)
                .read(Boolean.FALSE)
                .build();
        notificationRepository.save(notification);
        log.debug("Created {} notification for user {}", type, recipient.getId());
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationResponse> listMyNotifications(Pageable pageable) {
        UUID userId = currentUserService.getCurrentPrincipal().getId();
        Page<Notification> page = notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId, pageable);
        return PagedResponse.from(page.map(notificationMapper::toResponse));
    }

    @Transactional
    public NotificationResponse markAsRead(UUID notificationId) {
        UUID userId = currentUserService.getCurrentPrincipal().getId();
        Notification notification = notificationRepository.findByIdAndRecipientId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));
        notification.setRead(Boolean.TRUE);
        Notification saved = notificationRepository.save(notification);
        return notificationMapper.toResponse(saved);
    }
}
