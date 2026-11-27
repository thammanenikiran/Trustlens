package com.trustlens.notification.service;

import com.trustlens.notification.dto.NotificationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    Page<NotificationResponse> getMyNotifications(Pageable pageable);
    void markAsRead(String id);
    void markAllAsRead();
    long getUnreadCount();
    void sendNotification(String userId, String title, String message, String type, String relatedType, String relatedId);
}
