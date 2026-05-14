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
public class StockMovementEventConsumer {

    private final EventPublisher eventPublisher;

    @KafkaListener(
            topics = KafkaConfig.TOPIC_STOCK_MOVEMENT,
            groupId = "rxbuddy-stock-group",
            properties = {
                    "spring.json.value.default.type=com.rxbuddy.common.event.StockMovementEvent"
            }
    )
    public void handleStockMovement(StockMovementEvent event) {
        try {
            log.debug("Stock movement: {} {} units of product {} for tenant {}",
                    event.getMovementType(), event.getQuantity(),
                    event.getProductId(), event.getTenantId());

            // Publish audit event for stock movements
            AuditEvent audit = AuditEvent.builder()
                    .tenantId(event.getTenantId())
                    .userId(event.getPerformedBy())
                    .action(event.getMovementType())
                    .entityType("STOCK")
                    .entityId(event.getProductId())
                    .description(String.format("Stock %s: %d units. Reason: %s",
                            event.getMovementType(), event.getQuantity(), event.getReason()))
                    .timestamp(LocalDateTime.now())
                    .build();
            eventPublisher.publishAuditEvent(audit);

        } catch (Exception e) {
            log.error("Error processing stock movement event: {}", e.getMessage(), e);
        }
    }
}
