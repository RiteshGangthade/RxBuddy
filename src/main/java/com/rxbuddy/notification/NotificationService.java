package com.rxbuddy.notification;

import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.notification.dto.NotificationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getNotifications(Long tenantId, Pageable pageable) {
        Page<Notification> page = notificationRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(NotificationResponse::fromEntity)
                .toList());
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long tenantId) {
        return notificationRepository.countByTenantIdAndIsReadFalse(tenantId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long tenantId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", notificationId));

        if (!notification.getTenantId().equals(tenantId)) {
            throw new ResourceNotFoundException("Notification", "id", notificationId);
        }

        if (!notification.getIsRead()) {
            notification.setIsRead(true);
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void markAllAsRead(Long tenantId) {
        notificationRepository.markAllAsRead(tenantId, LocalDateTime.now());
    }

    @Transactional
    public void createNotification(Long tenantId, Long userId, String title, String message,
                                   String type, String referenceType, Long referenceId) {
        Notification notification = Notification.builder()
                .tenantId(tenantId)
                .userId(userId)
                .title(title)
                .message(message)
                .notificationType(type)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .build();

        notificationRepository.save(notification);
        log.debug("Created {} notification for tenant {}: {}", type, tenantId, title);
    }

    /**
     * Create notification only if a duplicate doesn't already exist since the given time.
     * Used by scheduler jobs to avoid duplicate alerts.
     */
    @Transactional
    public boolean createNotificationIfNotExists(Long tenantId, Long userId, String title, String message,
                                                  String type, String referenceType, Long referenceId,
                                                  LocalDateTime since) {
        boolean exists = notificationRepository.existsDuplicate(tenantId, type, referenceType, referenceId, since);
        if (exists) {
            return false;
        }
        createNotification(tenantId, userId, title, message, type, referenceType, referenceId);
        return true;
    }
}
