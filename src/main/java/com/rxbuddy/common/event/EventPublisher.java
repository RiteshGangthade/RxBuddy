package com.rxbuddy.common.event;

import com.rxbuddy.common.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishBillEvent(BillEvent event) {
        publish(KafkaConfig.TOPIC_BILL_CREATED, event.getTenantId().toString(), event);
    }

    public void publishBillCancelledEvent(BillEvent event) {
        publish(KafkaConfig.TOPIC_BILL_CANCELLED, event.getTenantId().toString(), event);
    }

    public void publishStockMovementEvent(StockMovementEvent event) {
        publish(KafkaConfig.TOPIC_STOCK_MOVEMENT, event.getTenantId().toString(), event);
    }

    public void publishNotificationEvent(NotificationEvent event) {
        publish(KafkaConfig.TOPIC_NOTIFICATION, event.getTenantId().toString(), event);
    }

    public void publishAuditEvent(AuditEvent event) {
        publish(KafkaConfig.TOPIC_AUDIT_EVENT, event.getTenantId().toString(), event);
    }

    private void publish(String topic, String key, Object event) {
        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(topic, key, event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event to topic {}: {}", topic, ex.getMessage(), ex);
            } else {
                log.debug("Published event to topic {} partition {} offset {}",
                        topic,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
