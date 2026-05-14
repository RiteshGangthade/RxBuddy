package com.rxbuddy.notification.scheduler;

import com.rxbuddy.notification.NotificationService;
import com.rxbuddy.platform.subscription.Subscription;
import com.rxbuddy.platform.subscription.SubscriptionRepository;
import com.rxbuddy.platform.tenant.Tenant;
import com.rxbuddy.platform.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionAlertJob {

    private final TenantRepository tenantRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final NotificationService notificationService;

    /**
     * Runs daily at 10 AM. Checks for subscriptions expiring within 7 days
     * and creates SUBSCRIPTION notifications.
     */
    @Scheduled(cron = "0 0 10 * * *")
    public void checkExpiringSubscriptions() {
        log.info("Starting subscription alert job");

        List<Tenant> tenants = tenantRepository.findAll().stream()
                .filter(t -> Boolean.TRUE.equals(t.getIsActive()) && t.getDeletedAt() == null)
                .toList();

        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        int totalAlerts = 0;

        for (Tenant tenant : tenants) {
            try {
                Optional<Subscription> subscriptionOpt = subscriptionRepository.findActiveByTenantId(tenant.getId());
                if (subscriptionOpt.isEmpty()) {
                    continue;
                }

                Subscription subscription = subscriptionOpt.get();
                long daysUntilExpiry = ChronoUnit.DAYS.between(today, subscription.getEndDate());

                if (daysUntilExpiry <= 7 && daysUntilExpiry >= 0) {
                    String planName = subscription.getPlan() != null ? subscription.getPlan().getName() : "current plan";
                    boolean created = notificationService.createNotificationIfNotExists(
                            tenant.getId(),
                            null,
                            "Subscription Expiring Soon",
                            String.format("Your %s subscription expires on %s (%d day%s remaining). Please renew to avoid service interruption.",
                                    planName,
                                    subscription.getEndDate(),
                                    daysUntilExpiry,
                                    daysUntilExpiry == 1 ? "" : "s"),
                            "SUBSCRIPTION",
                            "SUBSCRIPTION",
                            subscription.getId(),
                            todayStart
                    );
                    if (created) {
                        totalAlerts++;
                    }
                }
            } catch (Exception e) {
                log.error("Error checking subscription for tenant {}: {}", tenant.getId(), e.getMessage(), e);
            }
        }

        log.info("Subscription alert job completed. Created {} alerts.", totalAlerts);
    }
}
