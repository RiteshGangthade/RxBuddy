package com.rxbuddy.notification.scheduler;

import com.rxbuddy.catalog.product.Product;
import com.rxbuddy.catalog.product.ProductRepository;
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
public class LowStockAlertJob {

    private final TenantRepository tenantRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    /**
     * Runs daily at 8 AM. Checks stock levels for all active tenants
     * and creates LOW_STOCK notifications for products at or below reorder level.
     */
    @Scheduled(cron = "0 0 8 * * *")
    public void checkLowStock() {
        log.info("Starting low stock alert job");

        List<Tenant> tenants = tenantRepository.findAll().stream()
                .filter(t -> Boolean.TRUE.equals(t.getIsActive()) && t.getDeletedAt() == null)
                .toList();

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        int totalAlerts = 0;

        for (Tenant tenant : tenants) {
            try {
                List<Product> lowStockProducts = productRepository.findLowStock(tenant.getId());

                for (Product product : lowStockProducts) {
                    boolean created = notificationService.createNotificationIfNotExists(
                            tenant.getId(),
                            null,
                            "Low Stock: " + product.getName(),
                            String.format("Product '%s' (SKU: %s) is at or below reorder level. Current reorder level: %d.",
                                    product.getName(),
                                    product.getSku() != null ? product.getSku() : "N/A",
                                    product.getReorderLevel()),
                            "LOW_STOCK",
                            "PRODUCT",
                            product.getId(),
                            todayStart
                    );
                    if (created) {
                        totalAlerts++;
                    }
                }
            } catch (Exception e) {
                log.error("Error checking low stock for tenant {}: {}", tenant.getId(), e.getMessage(), e);
            }
        }

        log.info("Low stock alert job completed. Created {} alerts.", totalAlerts);
    }
}
