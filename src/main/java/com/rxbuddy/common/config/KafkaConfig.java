package com.rxbuddy.common.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    public static final String TOPIC_BILL_CREATED = "rxbuddy.bill.created";
    public static final String TOPIC_BILL_CANCELLED = "rxbuddy.bill.cancelled";
    public static final String TOPIC_STOCK_MOVEMENT = "rxbuddy.stock.movement";
    public static final String TOPIC_NOTIFICATION = "rxbuddy.notification.send";
    public static final String TOPIC_AUDIT_EVENT = "rxbuddy.audit.event";

    @Bean
    public NewTopic billCreatedTopic() {
        return TopicBuilder.name(TOPIC_BILL_CREATED)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic billCancelledTopic() {
        return TopicBuilder.name(TOPIC_BILL_CANCELLED)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic stockMovementTopic() {
        return TopicBuilder.name(TOPIC_STOCK_MOVEMENT)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic notificationTopic() {
        return TopicBuilder.name(TOPIC_NOTIFICATION)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic auditEventTopic() {
        return TopicBuilder.name(TOPIC_AUDIT_EVENT)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
