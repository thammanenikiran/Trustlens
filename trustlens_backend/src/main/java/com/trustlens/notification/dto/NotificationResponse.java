package com.trustlens.notification.dto;

import com.trustlens.notification.entity.Notification;

import java.time.Instant;

public record NotificationResponse(
        String id,
        String title,
        String message,
        String notificationType,
        String relatedEntityType,
        String relatedEntityId,
        boolean isRead,
        Instant createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.getNotificationType(),
                n.getRelatedEntityType(),
                n.getRelatedEntityId(),
                n.isRead(),
                n.getCreatedAt()
        );
    }
}
