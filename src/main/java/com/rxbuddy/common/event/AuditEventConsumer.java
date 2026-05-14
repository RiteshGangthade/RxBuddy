package com.rxbuddy.common.event;

import com.rxbuddy.common.config.KafkaConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AuditEventConsumer {

    @KafkaListener(
            topics = KafkaConfig.TOPIC_AUDIT_EVENT,
            groupId = "rxbuddy-audit-group",
            properties = {
                    "spring.json.value.default.type=com.rxbuddy.common.event.AuditEvent"
            }
    )
    public void handleAuditEvent(AuditEvent event) {
        try {
            log.info("AUDIT [tenant={}] [user={}] {} {} id={} — {}",
                    event.getTenantId(),
                    event.getUserId(),
                    event.getAction(),
                    event.getEntityType(),
                    event.getEntityId(),
                    event.getDescription());
        } catch (Exception e) {
            log.error("Error processing audit event: {}", e.getMessage(), e);
        }
    }
}
