package com.rxbuddy.notification.scheduler;

import com.rxbuddy.catalog.product.ProductBatch;
import com.rxbuddy.catalog.product.ProductBatchRepository;
import com.rxbuddy.notification.NotificationService;
import com.rxbuddy.platform.tenant.Tenant;
import com.rxbuddy.platform.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiryAlertJob {

    private final TenantRepository tenantRepository;
    private final ProductBatchRepository productBatchRepository;
    private final NotificationService notificationService;

    /**
     * Runs daily at 9 AM. Checks for product batches expiring within 30 days
     * and creates EXPIRY_ALERT notifications.
     */
    @Scheduled(cron = "0 0 9 * * *")
    public void checkExpiringBatches() {
        log.info("Starting expiry alert job");

        List<Tenant> tenants = tenantRepository.findAll().stream()
                .filter(t -> Boolean.TRUE.equals(t.getIsActive()) && t.getDeletedAt() == null)
                .toList();

        LocalDate thirtyDaysFromNow = LocalDate.now().plusDays(30);
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        int totalAlerts = 0;

        for (Tenant tenant : tenants) {
            try {
                List<ProductBatch> expiringBatches = productBatchRepository
                        .findByTenantIdAndExpiryDateBefore(tenant.getId(), thirtyDaysFromNow);

                for (ProductBatch batch : expiringBatches) {
                    if (!Boolean.TRUE.equals(batch.getIsActive())) {
                        continue;
                    }

                    String productName = batch.getProduct() != null ? batch.getProduct().getName() : "Unknown";
                    boolean created = notificationService.createNotificationIfNotExists(
                            tenant.getId(),
                            null,
                            "Expiry Alert: " + productName,
                            String.format("Batch '%s' of product '%s' expires on %s. Quantity remaining: %d.",
                                    batch.getBatchNumber() != null ? batch.getBatchNumber() : "N/A",
                                    productName,
                                    batch.getExpiryDate(),
                                    batch.getQuantity()),
                            "EXPIRY_ALERT",
                            "PRODUCT_BATCH",
                            batch.getId(),
                            todayStart
                    );
                    if (created) {
                        totalAlerts++;
                    }
                }
            } catch (Exception e) {
                log.error("Error checking expiring batches for tenant {}: {}", tenant.getId(), e.getMessage(), e);
            }
        }

        log.info("Expiry alert job completed. Created {} alerts.", totalAlerts);
    }
}
