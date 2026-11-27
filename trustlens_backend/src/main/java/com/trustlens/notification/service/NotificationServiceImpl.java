package com.trustlens.notification.service;

import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.notification.dto.NotificationResponse;
import com.trustlens.notification.entity.Notification;
import com.trustlens.notification.repository.NotificationRepository;
import com.trustlens.security.SecurityUtils;
import com.trustlens.user.entity.User;
import com.trustlens.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationServiceImpl(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMyNotifications(Pageable pageable) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(currentUserId, pageable)
                .map(NotificationResponse::from);
    }

    @Override
    @Transactional
    public void markAsRead(String id) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        Notification n = notificationRepository.findByIdAndUserId(id, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", id));
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Override
    @Transactional
    public void markAllAsRead() {
        String currentUserId = SecurityUtils.getCurrentUserId();
        notificationRepository.markAllAsReadForUser(currentUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount() {
        String currentUserId = SecurityUtils.getCurrentUserId();
        return notificationRepository.countByUserIdAndReadFalse(currentUserId);
    }

    @Override
    @Transactional
    public void sendNotification(String userId, String title, String message, String type, String relatedType, String relatedId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            log.warn("Cannot send notification to non-existent user {}", userId);
            return;
        }

        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setNotificationType(type);
        n.setRelatedEntityType(relatedType);
        n.setRelatedEntityId(relatedId);
        n.setRead(false);

        notificationRepository.save(n);
        log.debug("Sent in-app notification [{}] to user [{}]", title, userId);
    }
}
