package com.rxbuddy.common.event;

import com.rxbuddy.common.config.KafkaConfig;
import com.rxbuddy.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = KafkaConfig.TOPIC_NOTIFICATION,
            groupId = "rxbuddy-notification-group",
            properties = {
                    "spring.json.value.default.type=com.rxbuddy.common.event.NotificationEvent"
            }
    )
    public void handleNotificationEvent(NotificationEvent event) {
        try {
            log.debug("Received notification event: {} for tenant {}", event.getNotificationType(), event.getTenantId());

            notificationService.createNotification(
                    event.getTenantId(),
                    event.getUserId(),
                    event.getTitle(),
                    event.getMessage(),
                    event.getNotificationType(),
                    event.getReferenceType(),
                    event.getReferenceId()
            );

            log.debug("Processed notification event: {}", event.getTitle());
        } catch (Exception e) {
            log.error("Error processing notification event: {}", e.getMessage(), e);
        }
    }
}
