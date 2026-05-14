package com.rxbuddy.common.batch;

import com.rxbuddy.catalog.product.ProductBatch;
import com.rxbuddy.catalog.product.ProductBatchRepository;
import com.rxbuddy.common.event.EventPublisher;
import com.rxbuddy.common.event.NotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.data.RepositoryItemReader;
import org.springframework.batch.item.data.builder.RepositoryItemReaderBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class ExpiredStockJobConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final ProductBatchRepository productBatchRepository;
    private final EventPublisher eventPublisher;

    @Bean
    public Job expiredStockProcessingJob(Step expiredStockStep) {
        return new JobBuilder("expiredStockProcessingJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(expiredStockStep)
                .build();
    }

    @Bean
    public Step expiredStockStep() {
        return new StepBuilder("expiredStockStep", jobRepository)
                .<ProductBatch, ProductBatch>chunk(100, transactionManager)
                .reader(expiredBatchReader())
                .processor(expiredBatchProcessor())
                .writer(expiredBatchWriter())
                .build();
    }

    @Bean
    public RepositoryItemReader<ProductBatch> expiredBatchReader() {
        return new RepositoryItemReaderBuilder<ProductBatch>()
                .name("expiredBatchReader")
                .repository(productBatchRepository)
                .methodName("findByExpiryDateBeforeAndIsActiveTrue")
                .arguments(Collections.singletonList(LocalDate.now()))
                .pageSize(100)
                .sorts(Map.of("id", Sort.Direction.ASC))
                .build();
    }

    @Bean
    public ItemProcessor<ProductBatch, ProductBatch> expiredBatchProcessor() {
        return batch -> {
            log.debug("Processing expired batch: {} product: {}", batch.getBatchNumber(),
                    batch.getProduct() != null ? batch.getProduct().getName() : "unknown");
            batch.setIsActive(false);
            return batch;
        };
    }

    @Bean
    public ItemWriter<ProductBatch> expiredBatchWriter() {
        return batches -> {
            for (ProductBatch batch : batches) {
                productBatchRepository.save(batch);

                String productName = batch.getProduct() != null ? batch.getProduct().getName() : "Unknown";
                eventPublisher.publishNotificationEvent(NotificationEvent.builder()
                        .tenantId(batch.getTenantId())
                        .title("Expired Batch Deactivated: " + productName)
                        .message(String.format("Batch '%s' of '%s' expired on %s and has been deactivated. Qty: %d",
                                batch.getBatchNumber(), productName, batch.getExpiryDate(), batch.getQuantity()))
                        .notificationType("EXPIRY_ALERT")
                        .referenceType("PRODUCT_BATCH")
                        .referenceId(batch.getId())
                        .timestamp(LocalDateTime.now())
                        .build());
            }
            log.info("Processed {} expired batches", batches.size());
        };
    }
}
