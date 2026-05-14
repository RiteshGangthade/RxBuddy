package com.rxbuddy.common.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.Getter;
import org.springframework.stereotype.Component;

@Getter
@Component
public class MetricsConfig {

    private final Counter billsCreatedCounter;
    private final Counter billsCancelledCounter;
    private final Counter stockMovementsCounter;
    private final Counter notificationsCounter;
    private final Counter kafkaEventsPublishedCounter;
    private final Counter kafkaEventsConsumedCounter;
    private final Counter batchJobsExecutedCounter;
    private final Counter cacheHitsCounter;
    private final Counter cacheMissesCounter;
    private final Timer billCreationTimer;
    private final Timer reportGenerationTimer;

    public MetricsConfig(MeterRegistry registry) {
        this.billsCreatedCounter = Counter.builder("rxbuddy.bills.created")
                .description("Total number of bills created")
                .register(registry);

        this.billsCancelledCounter = Counter.builder("rxbuddy.bills.cancelled")
                .description("Total number of bills cancelled")
                .register(registry);

        this.stockMovementsCounter = Counter.builder("rxbuddy.stock.movements")
                .description("Total stock movements")
                .register(registry);

        this.notificationsCounter = Counter.builder("rxbuddy.notifications.created")
                .description("Total notifications created")
                .register(registry);

        this.kafkaEventsPublishedCounter = Counter.builder("rxbuddy.kafka.events.published")
                .description("Total Kafka events published")
                .register(registry);

        this.kafkaEventsConsumedCounter = Counter.builder("rxbuddy.kafka.events.consumed")
                .description("Total Kafka events consumed")
                .register(registry);

        this.batchJobsExecutedCounter = Counter.builder("rxbuddy.batch.jobs.executed")
                .description("Total batch jobs executed")
                .register(registry);

        this.cacheHitsCounter = Counter.builder("rxbuddy.cache.hits")
                .description("Total cache hits")
                .register(registry);

        this.cacheMissesCounter = Counter.builder("rxbuddy.cache.misses")
                .description("Total cache misses")
                .register(registry);

        this.billCreationTimer = Timer.builder("rxbuddy.bills.creation.time")
                .description("Time taken to create a bill")
                .register(registry);

        this.reportGenerationTimer = Timer.builder("rxbuddy.reports.generation.time")
                .description("Time taken to generate a report")
                .register(registry);
    }
}
