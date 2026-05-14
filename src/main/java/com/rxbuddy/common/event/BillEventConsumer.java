package com.rxbuddy.common.event;

import com.rxbuddy.common.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class BillEventConsumer {

    private final EventPublisher eventPublisher;

    @KafkaListener(
            topics = KafkaConfig.TOPIC_BILL_CREATED,
            groupId = "rxbuddy-bill-notification-group",
            properties = {
                    "spring.json.value.default.type=com.rxbuddy.common.event.BillEvent"
            }
    )
    public void handleBillCreated(BillEvent event) {
        try {
            log.debug("Received bill created event: {} for tenant {}", event.getBillNumber(), event.getTenantId());

            // Publish notification for the bill creation
            NotificationEvent notification = NotificationEvent.builder()
                    .tenantId(event.getTenantId())
                    .userId(event.getUserId())
                    .title("New Bill: " + event.getBillNumber())
                    .message(String.format("Bill %s created for ₹%s (%d items)",
                            event.getBillNumber(), event.getTotalAmount(), event.getItemCount()))
                    .notificationType("BILL_CREATED")
                    .referenceType("BILL")
                    .referenceId(event.getBillId())
                    .timestamp(LocalDateTime.now())
                    .build();
            eventPublisher.publishNotificationEvent(notification);

            // Publish audit event
            AuditEvent audit = AuditEvent.builder()
                    .tenantId(event.getTenantId())
                    .userId(event.getUserId())
                    .action("CREATE")
                    .entityType("BILL")
                    .entityId(event.getBillId())
                    .description("Bill " + event.getBillNumber() + " created, total: ₹" + event.getTotalAmount())
                    .timestamp(LocalDateTime.now())
                    .build();
            eventPublisher.publishAuditEvent(audit);

        } catch (Exception e) {
            log.error("Error processing bill created event: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(
            topics = KafkaConfig.TOPIC_BILL_CANCELLED,
            groupId = "rxbuddy-bill-cancel-group",
            properties = {
                    "spring.json.value.default.type=com.rxbuddy.common.event.BillEvent"
            }
    )
    public void handleBillCancelled(BillEvent event) {
        try {
            log.debug("Received bill cancelled event: {} for tenant {}", event.getBillNumber(), event.getTenantId());

            NotificationEvent notification = NotificationEvent.builder()
                    .tenantId(event.getTenantId())
                    .userId(event.getUserId())
                    .title("Bill Cancelled: " + event.getBillNumber())
                    .message(String.format("Bill %s has been cancelled. Amount: ₹%s",
                            event.getBillNumber(), event.getTotalAmount()))
                    .notificationType("BILL_CANCELLED")
                    .referenceType("BILL")
                    .referenceId(event.getBillId())
                    .timestamp(LocalDateTime.now())
                    .build();
            eventPublisher.publishNotificationEvent(notification);

            AuditEvent audit = AuditEvent.builder()
                    .tenantId(event.getTenantId())
                    .userId(event.getUserId())
                    .action("CANCEL")
                    .entityType("BILL")
                    .entityId(event.getBillId())
                    .description("Bill " + event.getBillNumber() + " cancelled")
                    .timestamp(LocalDateTime.now())
                    .build();
            eventPublisher.publishAuditEvent(audit);

        } catch (Exception e) {
            log.error("Error processing bill cancelled event: {}", e.getMessage(), e);
        }
    }
}
